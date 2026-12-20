import { test, expect } from "@playwright/test";

import { selectGymByName } from "../helpers/gym-search";
import { fillRaidForm } from "../helpers/raid-form";
import { deleteRaidsByName } from "../helpers/raid-api";

// Gym y jefe distintos de los del spec de ciclo de vida para evitar interferencias.
const GYM = "Babillas";
const BOSS_SEARCH = "charmander";
const BOSS = "Charmander";
const LEVEL = "Nivel 5";
const CARD_LABEL = `Raid de ${BOSS} en ${GYM}`;
const SECONDARY_STATE = ".auth/secondary.json";

/**
 * 3.4 — Tiempo real (SSE): el usuario secundario tiene la lista de raids abierta;
 * el usuario principal publica una raid y esta aparece en la lista del secundario
 * SIN recargar la página (el stream SSE emite `raid_created` y la pantalla
 * `/raids` resincroniza la lista).
 *
 * Se usan dos contextos de navegador aislados (primario = fixture `page`,
 * secundario = contexto manual con su propio `storageState`) para simular a dos
 * usuarios reales con sesiones independientes.
 */
test.describe("tiempo real (SSE)", () => {
  test.beforeEach(async ({ page }) => {
    // Estado limpio: borra leftovers de corridas fallidas previas.
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test("la raid publicada por el principal aparece en el secundario sin recargar", async ({
    page,
    browser,
  }) => {
    // Secundario: abre /raids y espera a que su EventSource se conecte al stream.
    const secContext = await browser.newContext({ storageState: SECONDARY_STATE });
    const secPage = await secContext.newPage();
    try {
      // El EventSource se abre al cargarse la app (singleton de raíz). Se espera su
      // PETICIÓN, no su respuesta: el evento `response` de los streams SSE no se
      // emite de forma fiable en Playwright (a veces never llega), mientras que la
      // petición del EventSource sí. El listener se registra antes de navegar para
      // no perderla. Tras la petición, `onopen` y el registro del emitter en el
      // backend se completan en milisegundos (margen corto a continuación).
      const sseOpened = secPage.waitForRequest(
        (req) => req.url().includes("/api/v1/raids/stream"),
        { timeout: 20_000 },
      );
      await secPage.goto("/raids");
      await sseOpened;
      await secPage.waitForTimeout(500);

      // Principal: publica la raid por la UI (formulario → "Publicar raid").
      await selectGymByName(page, GYM);
      await fillRaidForm(page, { pokemon: BOSS_SEARCH, level: LEVEL });
      await page.locator("button.publish-button").click();
      await page.waitForURL(/\/raids/);

      // El secundario ve la raid sin recargar: el SSE dispara el resync de la lista.
      await expect(secPage.locator(`[aria-label="${CARD_LABEL}"]`)).toBeVisible({
        timeout: 15_000,
      });
    } finally {
      // Limpieza por API como el creador (primario) + cierre del contexto secundario.
      await deleteRaidsByName(page, GYM, BOSS);
      await secContext.close();
    }
  });
});