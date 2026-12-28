import { test, expect } from "@playwright/test";

import { createRaidViaApi } from "../helpers/nearby";
import { deleteRaidsByName } from "../helpers/raid-api";
import { raidCard } from "../helpers/raid-card";

// Gym distintivo del seed (Barrancabermeja); único por título.
const GYM = "Armadillos";
const GYM_ID = "3996a99c-2151-50b0-b8a6-108de0bd3c61";
const BOSS = "Snorlax";
// Gimnasio del sur del seed (~0,6 km del punto de prueba) para el marcador.
const GYM_SOUTH = "Iglesia nuestra señora del Carmen";
// Punto de prueba junto a los gimnasios del sur (zona Ecopetrol).
const POINT = { latitude: 6.94, longitude: -73.77 };

/**
 * 3.6 — Accesibilidad por teclado (change frontend-accessibility-fixes): las
 * acciones principales de la app son operables solo con teclado y el clic en
 * el cuerpo de las tarjetas ya no las ejecuta.
 *
 * Cubre los cinco escenarios del spec `e2e-testing`: selección de gimnasio por
 * teclado, modal de mapa por teclado, navegación al inicio desde la marca del
 * header, nombre del gimnasio en el marcador del mapa de cercanía y la no-acción
 * del clic en el cuerpo de las tarjetas.
 */
test.describe("accesibilidad por teclado", () => {
  test.beforeEach(async ({ page }) => {
    // Estado limpio: borra leftovers de corridas fallidas previas.
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test.afterEach(async ({ page }) => {
    // Limpieza de las raids creadas vía API en este spec.
    await deleteRaidsByName(page, GYM, BOSS);
  });

  test("la selección de gimnasio funciona solo con teclado", async ({ page }) => {
    await page.goto("/");
    await page.locator("#gym-search").fill(GYM);
    const card = page
      .locator(".gym-card", { has: page.locator(".gym-title", { hasText: GYM }) })
      .first();
    await card.waitFor({ state: "visible", timeout: 15_000 });

    // El botón nativo "Seleccionar" recibe el foco y Enter dispara la selección.
    await card.locator(".gym-select").focus();
    await page.keyboard.press("Enter");
    await page.waitForURL(/\/formato/, { timeout: 10_000 });
    await expect(page.locator(".gym-summary h1")).toHaveText(GYM, { timeout: 10_000 });
  });

  test("el modal de mapa se abre con teclado desde el botón 'Ver mapa'", async ({ page }) => {
    await createRaidViaApi(page, GYM_ID, BOSS);
    await page.goto("/raids");
    const card = raidCard(page, BOSS, GYM);
    await expect(card).toBeVisible({ timeout: 10_000 });

    await card.locator(".map-button").focus();
    await page.keyboard.press("Enter");
    const dialog = page.locator("mat-dialog-container");
    await expect(dialog).toBeVisible();
    await expect(dialog.locator("iframe")).toHaveAttribute("title", `Mapa del gimnasio ${GYM}`);
  });

  test("la marca del header navega al inicio con teclado", async ({ page }) => {
    await page.goto("/raids");
    const brand = page.locator("a.brand");
    await expect(brand).toBeVisible();

    await brand.focus();
    await page.keyboard.press("Enter");
    await expect(page.locator(".gym-card").first()).toBeVisible({ timeout: 10_000 });
  });

  test("el marcador del mapa de cercanía muestra el gimnasio con teclado", async ({
    page,
    context,
  }) => {
    await context.grantPermissions(["geolocation"], { origin: "http://localhost:4200" });
    await context.setGeolocation(POINT);
    await page.goto("/");
    await page.locator(".gym-card").first().waitFor({ timeout: 15_000 });

    // Activa "Cerca de mí": el mapa de cercanía se muestra con sus marcadores.
    await page.locator("#gym-nearby").click();
    // Leaflet da foco (tabindex) y activación con Enter al icono del marcador;
    // el nombre accesible llega por el atributo `alt` del icono.
    const marker = page
      .locator(`app-nearby-gyms-map img.leaflet-marker-icon[alt="${GYM_SOUTH}"]`)
      .first();
    await expect(marker).toBeVisible({ timeout: 15_000 });
    await marker.focus();
    await page.keyboard.press("Enter");
    await expect(page.locator(".leaflet-popup-content")).toContainText(GYM_SOUTH, {
      timeout: 10_000,
    });
  });

  test("el clic en el cuerpo de las tarjetas no ejecuta la acción", async ({ page }) => {
    // Gimnasio: el clic en el cuerpo no navega al formulario.
    await page.goto("/");
    await page.locator("#gym-search").fill(GYM);
    const gymCard = page
      .locator(".gym-card", { has: page.locator(".gym-title", { hasText: GYM }) })
      .first();
    await gymCard.waitFor({ state: "visible", timeout: 15_000 });
    await gymCard.locator(".gym-title").click();
    expect(page.url()).not.toContain("/formato");

    // Raid: el clic en el cuerpo no abre el modal de mapa.
    await createRaidViaApi(page, GYM_ID, BOSS);
    await page.goto("/raids");
    const card = raidCard(page, BOSS, GYM);
    await expect(card).toBeVisible({ timeout: 10_000 });
    await card.locator(".raid-boss-name").click();
    await expect(page.locator("mat-dialog-container")).toHaveCount(0);
  });
});