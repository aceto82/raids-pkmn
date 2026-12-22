import { test, expect } from "@playwright/test";

import { selectGymByName } from "../helpers/gym-search";
import { fillRaidForm } from "../helpers/raid-form";
import { deleteRaidsByName } from "../helpers/raid-api";

// Gym distintivo del seed (Barrancabermeja); único por título.
const GYM = "Armadillos";
// Jefe del snapshot (nombre en minúsculas); el formato lo capitaliza ("Snorlax").
const BOSS_SEARCH = "snorlax";
const BOSS = "Snorlax";
const LEVEL = "Nivel 5";
// aria-label de la card: 'Raid de ' + bossName + ' en ' + gym.name.
const CARD_LABEL = `Raid de ${BOSS} en ${GYM}`;

/**
 * 3.3 — Ciclo de vida de la raid: el usuario principal la publica (formulario →
 * "Publicar raid" → redirección a /raids), aparece en la lista, confirma y quita
 * su confirmación (el conteo sube y baja) y finalmente la borra como creador (el
 * control de borrado solo se muestra al creador, vía `canDelete`).
 *
 * Idempotencia: la limpieza por API en `beforeEach`/`afterEach` garantiza que una
 * corrida parcial no deje la raid publicada, de modo que dos ejecuciones
 * consecutivas sobre el mismo stack pasan sin limpieza manual.
 */
test.describe("ciclo de vida de la raid", () => {
  test.beforeEach(async ({ page }) => {
    // Estado limpio: borra leftovers de corridas fallidas previas (evita además
    // violaciones de strict-mode por cards duplicadas con el mismo aria-label).
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test.afterEach(async ({ page }) => {
    // Red de seguridad: si el test falló antes de borrar por UI, limpia por API.
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test("publicar, confirmar, quitar confirmación y borrar como creador", async ({ page }) => {
    await selectGymByName(page, GYM);
    await fillRaidForm(page, { pokemon: BOSS_SEARCH, level: LEVEL });

    await page.locator("button.create-button").click();
    await page.waitForURL(/\/raids/);

    const card = page.locator(`[aria-label="${CARD_LABEL}"]`);
    await expect(card).toBeVisible({ timeout: 10_000 });

    // Estado inicial: initialConfirmed=1 (formulario) y el creador aún no ha
    // confirmado explícitamente (confirmedByMe=false).
    await expect(card).toContainText("1 de 20");
    const confirmButton = card.locator("button.confirm-button");
    await expect(confirmButton).toHaveAttribute("aria-label", "Confirmar asistencia");
    await expect(confirmButton).toHaveAttribute("aria-pressed", "false");

    // Confirmar: el conteo sube a 2 y el botón pasa a "Quitar confirmación".
    await confirmButton.click();
    await expect(card).toContainText("2 de 20");
    await expect(confirmButton).toHaveAttribute("aria-label", "Quitar confirmación");
    await expect(confirmButton).toHaveAttribute("aria-pressed", "true");

    // Quitar la confirmación: el conteo vuelve a 1.
    await confirmButton.click();
    await expect(card).toContainText("1 de 20");
    await expect(confirmButton).toHaveAttribute("aria-label", "Confirmar asistencia");
    await expect(confirmButton).toHaveAttribute("aria-pressed", "false");

    // Borrar como creador: la card se elimina de la lista (update optimista).
    await card.locator("button.delete-button").click();
    await expect(card).toHaveCount(0);
  });
});