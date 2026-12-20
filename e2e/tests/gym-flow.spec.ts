import { test, expect } from "@playwright/test";

import { selectGymByName } from "../helpers/gym-search";
import { fillRaidForm } from "../helpers/raid-form";

// Gym distintivo del seed (Barrancabermeja); único por título.
const GYM = "Armadillos";
// Jefe del snapshot (nombre en minúsculas); el formato lo capitaliza ("Snorlax").
const BOSS_SEARCH = "snorlax";
const BOSS = "Snorlax";
const LEVEL = "Nivel 5";

/**
 * 3.2 — Flujo principal: buscar un gimnasio, llenar el formulario, generar el
 * formato y verificar que quedó copiado al portapapeles (la funcionalidad central
 * de la app: texto formateado listo para pegar en un chat).
 */
test("flujo de gym: buscar, formulario, generar formato y clipboard", async ({ page }) => {
  await selectGymByName(page, GYM);
  await fillRaidForm(page, { pokemon: BOSS_SEARCH, level: LEVEL });

  await page.getByRole("button", { name: "Generar formato" }).click();

  // La escritura al portapapeles es asíncrona: se espera a que el texto aparezca
  // (marcador: el nombre del gym, propio de esta corrida).
  await expect
    .poll(() => page.evaluate(() => navigator.clipboard.readText().catch(() => "")), {
      timeout: 5_000,
    })
    .toContain(GYM);

  const text = await page.evaluate(() => navigator.clipboard.readText());
  expect(text).toContain(BOSS);
  expect(text).toContain(LEVEL);
});