import type { Page } from "@playwright/test";

/**
 * Selecciona un gimnasio por nombre desde la home (`/`): escribe en la búsqueda
 * (`#gym-search`), espera la card filtrada y pulsa "Seleccionar", que navega a
 * `/formato` (el formulario de raid).
 *
 * El seed de gimnasios es determinista (uuid5, 87 gimnasios de Barrancabermeja),
 * así que los tests pasan nombres distintivos del catálogo. La coincidencia de
 * texto es subcadena, por lo que el nombre debe ser lo bastante específico.
 */
export async function selectGymByName(page: Page, gymName: string): Promise<void> {
  await page.goto("/");
  await page.locator("#gym-search").fill(gymName);

  const card = page
    .locator(".gym-card", { has: page.locator(".gym-title", { hasText: gymName }) })
    .first();
  await card.waitFor({ state: "visible", timeout: 15_000 });
  // El botón "Seleccionar" emite `selected` sin burbujear a la card (evita pulsar
  // por encima del botón de coordenadas, que no selecciona).
  await card.locator(".gym-select").click();
  await page.waitForURL(/\/formato/, { timeout: 10_000 });
}