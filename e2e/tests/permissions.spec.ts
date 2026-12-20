import { test, expect } from "@playwright/test";

import { selectGymByName } from "../helpers/gym-search";
import { fillRaidForm } from "../helpers/raid-form";
import { deleteRaidsByName, findRaidByName, BACKEND_URL } from "../helpers/raid-api";

// Gym y jefe distintos de los de los specs anteriores para evitar interferencias.
const GYM = "Bella mujer";
const BOSS_SEARCH = "bulbasaur";
const BOSS = "Bulbasaur";
const LEVEL = "Nivel 5";
const CARD_LABEL = `Raid de ${BOSS} en ${GYM}`;
const SECONDARY_STATE = ".auth/secondary.json";

/**
 * 3.5 — Permisos de borrado: el usuario secundario ve la raid del principal, pero
 * el control de borrado NO se muestra en la interfaz (`canDelete` solo es true
 * para el creador) y, si intenta borrarla por API, recibe 403 (AccessDenied).
 *
 * El secundario sí puede ver la raid e interactuar con ella (confirmar); la
 * restricción es específica del borrado.
 */
test.describe("permisos de borrado", () => {
  test.beforeEach(async ({ page }) => {
    // Estado limpio: borra leftovers de corridas fallidas previas.
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test("el secundario ve la raid del principal pero no puede borrarla", async ({
    page,
    browser,
  }) => {
    const secContext = await browser.newContext({ storageState: SECONDARY_STATE });
    const secPage = await secContext.newPage();
    try {
      // Principal: publica la raid.
      await selectGymByName(page, GYM);
      await fillRaidForm(page, { pokemon: BOSS_SEARCH, level: LEVEL });
      await page.locator("button.publish-button").click();
      await page.waitForURL(/\/raids/);

      // Secundario: la raid es visible en su lista (se carga fresca, ya publicada).
      await secPage.goto("/raids");
      const card = secPage.locator(`[aria-label="${CARD_LABEL}"]`);
      await expect(card).toBeVisible({ timeout: 10_000 });

      // El control de borrado solo se renderiza para el creador (canDelete=false).
      await expect(card.locator("button.delete-button")).toHaveCount(0);
      // El secundario sí puede interactuar (confirmar); la restricción es el borrado.
      await expect(card.locator("button.confirm-button")).toBeVisible();

      // Secundario intenta borrar por API → 403 (no es el creador).
      const raid = await findRaidByName(secPage, GYM, BOSS);
      expect(raid).not.toBeNull();
      const delRes = await secPage.request.delete(`${BACKEND_URL}/api/v1/raids/${raid?.id}`);
      expect(delRes.status()).toBe(403);
    } finally {
      // Limpieza como creador (primario) + cierre del contexto secundario.
      await deleteRaidsByName(page, GYM, BOSS);
      await secContext.close();
    }
  });
});