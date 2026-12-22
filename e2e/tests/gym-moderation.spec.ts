import { test, expect } from "@playwright/test";

const GYM_NAME = `Gym E2E ${Date.now()}`;

/**
 * Flujo de moderación de gimnasios (change gym-moderation-frontend): un
 * usuario común crea un gimnasio (queda PENDIENTE) y un administrador lo
 * aprueba desde el panel. Las credenciales provienen de las variables de
 * entorno de E2E (nunca versionadas).
 */
test("usuario común crea un gimnasio y el administrador lo aprueba", async ({ page }) => {
  // Creación como usuario principal.
  await page.goto("/nuevo");
  await page.fill("#gym-name", GYM_NAME);
  await page.fill("#gym-address", "Calle E2E 123");
  await page.fill("#gym-city", "Bucaramanga");
  await page.fill("#gym-latitude", "7.1193");
  await page.fill("#gym-longitude", "-73.1198");
  await page.locator("form").getByRole("button", { name: "Crear gimnasio" }).click();

  const card = page.locator("mat-card", { hasText: GYM_NAME });
  await expect(card).toBeVisible();
  await expect(card.getByText("PENDIENTE")).toBeVisible();
});

test("elegir la ubicación con un clic en el mapa", async ({ page }) => {
  await page.goto("/nuevo");
  await page.locator(".leaflet-container").waitFor();
  await page.locator(".leaflet-container").click({ position: { x: 200, y: 150 } });
  await expect(page.locator("#gym-latitude")).not.toHaveValue("");
  await expect(page.locator("#gym-longitude")).not.toHaveValue("");
});

test("panel de administración: aprobar un gimnasio", async ({ browser }) => {
  const context = await browser.newContext({ storageState: ".auth/admin.json" });
  const page = await context.newPage();

  await page.goto("/admin");
  await page.getByText("PENDIENTE").first().waitFor();

  const row = page.locator("mat-card", { hasText: GYM_NAME });
  await expect(row).toBeVisible();
  await row.getByRole("button", { name: "Aprobar" }).click();
  await expect(row.getByText("ACTIVO")).toBeVisible();

  await context.close();
});
