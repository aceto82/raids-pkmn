import { test, expect } from "@playwright/test";

import { selectGymByName } from "../helpers/gym-search";
import { fillRaidForm } from "../helpers/raid-form";
import { deleteRaidsByName } from "../helpers/raid-api";
import { raidCard } from "../helpers/raid-card";

// Gym distintivo del seed (Barrancabermeja); único por título.
const GYM = "Armadillos";
// Jefe del snapshot (nombre en minúsculas).
const BOSS_SEARCH = "snorlax";
const BOSS = "Snorlax";
const LEVEL = "Nivel 5";

/**
 * Flujo principal: buscar un gimnasio, llenar el formulario y publicar la
 * raid (botón "Crear raid"), verificando que aparece en la lista de raids.
 */
test("flujo de gym: buscar, formulario y publicar raid", async ({ page }) => {
  await deleteRaidsByName(page, GYM, BOSS);
  await selectGymByName(page, GYM);
  await fillRaidForm(page, { pokemon: BOSS_SEARCH, level: LEVEL });

  await page.locator("button.create-button").click();
  await page.waitForURL(/\/raids/);

  await expect(raidCard(page, BOSS, GYM)).toBeVisible({ timeout: 10_000 });
  await deleteRaidsByName(page, GYM, BOSS);
});
