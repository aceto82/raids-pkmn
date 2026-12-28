import { test, expect } from "@playwright/test";
import type { Page } from "@playwright/test";

import { createRaidViaApi } from "../helpers/nearby";
import { deleteRaidsByName } from "../helpers/raid-api";
import { raidCard } from "../helpers/raid-card";

// Gimnasios del seed (V2__seed_data.sql, 87 de Barrancabermeja) usados como
// referencia de distancia. El punto de prueba cae junto a los gimnasios del
// sur (zona Ecopetrol), a ~16 km del centro de la ciudad.
const GYM_SOUTH = "Iglesia nuestra señora del Carmen"; // ~0,6 km del punto de prueba.
const GYM_SOUTH_ID = "ada369eb-b17b-5262-977d-e8ffd0a28e28";
const GYM_CITY = "Armadillos"; // ~16 km del punto de prueba (centro de la ciudad).
const GYM_CITY_ID = "3996a99c-2151-50b0-b8a6-108de0bd3c61";
const POINT = { latitude: 6.94, longitude: -73.77 };
const BOSS = "Snorlax";

/** Convierte la etiqueta "3,2 km" (separador decimal local) a número. */
function parseDistance(text: string | null): number {
  const match = text?.match(/([\d.,]+)\s*km/);
  return match ? Number(match[1].replace(",", ".")) : Number.NaN;
}

/** Distancias de todas las tarjetas visibles, en orden de DOM. */
async function visibleDistances(page: Page, cardSelector: string): Promise<number[]> {
  const labels = await page.locator(`${cardSelector} .meta-distance`).allTextContents();
  return labels.map(parseDistance);
}

const RADIUS_ORDER = [10, 25, 40, 55];

/**
 * Cambia el radio del filtro navegando el mat-select con teclado.
 *
 * Se evita hacer clic en la `mat-option` del overlay: el panel de Material se
 * re-renderiza durante la animación de apertura y el elemento se desprende del
 * DOM (flakeo conocido en E2E). Al abrir el panel, el foco queda en la opción
 * seleccionada; con flechas se llega a la deseada y Enter confirma.
 */
async function selectRadius(page: Page, selectId: string, km: number): Promise<void> {
  const select = page.locator(`#${selectId}`);
  await select.click();
  const currentText = (await select.locator(".mat-mdc-select-value").textContent()) ?? "";
  const currentKm = Number(currentText.match(/(\d+)/)?.[1]);
  let steps = RADIUS_ORDER.indexOf(km) - RADIUS_ORDER.indexOf(currentKm);
  while (steps > 0) {
    await page.keyboard.press("ArrowDown");
    steps -= 1;
  }
  while (steps < 0) {
    await page.keyboard.press("ArrowUp");
    steps += 1;
  }
  await page.keyboard.press("Enter");
}

/** Espera (con reintentos) a que el refetch deje todas las distancias visibles dentro del predicado. */
async function waitForDistances(
  page: Page,
  cardSelector: string,
  predicate: (distances: number[]) => boolean,
  timeout = 10_000,
): Promise<void> {
  await expect
    .poll(
      async () => {
        const distances = await visibleDistances(page, cardSelector);
        return distances.length > 0 && predicate(distances);
      },
      { timeout },
    )
    .toBeTruthy();
}

test.describe("filtro de cercanía — gimnasios", () => {
  test.beforeEach(async ({ context }) => {
    // Geolocalización simulada junto a los gimnasios del sur del seed.
    await context.grantPermissions(["geolocation"], { origin: "http://localhost:4200" });
    await context.setGeolocation(POINT);
  });

  test("filtra por radio, ordena por cercanía y muestra distancias", async ({ page }) => {
    await page.goto("/");
    await page.locator(".gym-card").first().waitFor({ timeout: 15_000 });

    // Activa "Cerca de mí" (radio inicial 40 km).
    await page.locator("#gym-nearby").click();
    await page.locator(".meta-distance").first().waitFor({ timeout: 15_000 });

    // El selector de ciudad queda deshabilitado (filtros excluyentes).
    await expect(page.locator("#gym-city")).toHaveClass(/mat-mdc-select-disabled/);

    // El gimnasio más cercano al punto de prueba encabeza la lista con su
    // distancia; las distancias visibles van en orden ascendente.
    const firstCard = page.locator(".gym-card").first();
    await expect(firstCard.locator(".gym-title")).toHaveText(GYM_SOUTH);
    expect(parseDistance(await firstCard.locator(".meta-distance").textContent())).toBeLessThanOrEqual(1);

    const distances = await visibleDistances(page, ".gym-card");
    expect(distances.length).toBeGreaterThan(0);
    for (let i = 1; i < distances.length; i += 1) {
      expect(distances[i]).toBeGreaterThanOrEqual(distances[i - 1]);
    }

    // Radio 10 km: todas las distancias visibles <= 10 (se espera el refetch).
    await selectRadius(page, "gym-radius", 10);
    await waitForDistances(page, ".gym-card", (ds) => ds.every((d) => d <= 10));
    await expect(page.locator(".gym-card", { hasText: GYM_CITY })).toHaveCount(0);
    const count10 = (await visibleDistances(page, ".gym-card")).length;

    // Radio 25 km: el conjunto de resultados vuelve a crecer y todo <= 25.
    await selectRadius(page, "gym-radius", 25);
    await waitForDistances(page, ".gym-card", (ds) => ds.length > count10 && ds.every((d) => d <= 25));
  });

  test("activar cercanía limpia y deshabilita el filtro por ciudad", async ({ page }) => {
    await page.goto("/");
    await page.locator(".gym-card").first().waitFor({ timeout: 15_000 });

    // Filtra primero por ciudad.
    await page.locator("#gym-city").click();
    await page.locator("mat-option", { hasText: "Barrancabermeja" }).first().click();
    await page.locator(".gym-card").first().waitFor({ timeout: 15_000 });

    // Al activar la cercanía la ciudad se limpia y el selector se deshabilita.
    await page.locator("#gym-nearby").click();
    await expect(page.locator("#gym-city")).toHaveClass(/mat-mdc-select-disabled/);
    await expect(page.locator("#gym-city .mat-mdc-select-value")).toHaveText(
      "Todas las ciudades",
    );
  });

  test("permiso denegado muestra aviso y deshabilita el control", async ({ page, context }) => {
    // Sin permiso de geolocalización: el navegador deniega la posición.
    await context.clearPermissions();
    await page.goto("/");
    await page.locator(".gym-card").first().waitFor({ timeout: 15_000 });

    await page.locator("#gym-nearby").click();
    await expect(page.locator(".nearby-warning")).toBeVisible({ timeout: 15_000 });
    await expect(page.locator("#gym-nearby input")).toBeDisabled();
    // El listado sigue funcionando sin filtro de ubicación.
    await expect(page.locator(".gym-card").first()).toBeVisible();
  });
});

test.describe("filtro de cercanía — raids", () => {
  test.beforeEach(async ({ page, context }) => {
    // Estado limpio y dos raids de referencia: una junto al punto de prueba
    // (~0,6 km) y otra en el centro de la ciudad (~16 km).
    await deleteRaidsByName(page, GYM_SOUTH, BOSS);
    await deleteRaidsByName(page, GYM_CITY, BOSS);
    await createRaidViaApi(page, GYM_SOUTH_ID, BOSS);
    await createRaidViaApi(page, GYM_CITY_ID, BOSS);
    await context.grantPermissions(["geolocation"], { origin: "http://localhost:4200" });
    await context.setGeolocation(POINT);
  });

  test.afterEach(async ({ page }) => {
    await deleteRaidsByName(page, GYM_SOUTH, BOSS);
    await deleteRaidsByName(page, GYM_CITY, BOSS);
  });

  test("filtra raids por radio, ordena por cercanía y muestra distancias", async ({ page }) => {
    await page.goto("/raids");
    await page.locator(".raid-card").first().waitFor({ timeout: 15_000 });

    // Activa "Cerca de mí" (radio inicial 40 km).
    await page.locator("#raid-nearby").click();
    await page.locator(".meta-distance").first().waitFor({ timeout: 15_000 });

    // El selector de ciudad queda deshabilitado (filtros excluyentes).
    await expect(page.locator("#raid-city")).toHaveClass(/mat-mdc-select-disabled/);

    // Ambas raids visibles, ordenadas por cercanía: la del sur (~0,6 km) antes
    // que la del centro (~16 km).
    const southCard = raidCard(page, BOSS, GYM_SOUTH);
    const cityCard = raidCard(page, BOSS, GYM_CITY);
    await expect(southCard).toBeVisible();
    await expect(cityCard).toBeVisible();
    // Orden por cercanía: los nombres de gym de las tarjetas, en orden de DOM.
    const gymNames = await page
      .locator(".raid-card .raid-gym-name")
      .evaluateAll((names) => names.map((name) => name.textContent?.trim()));
    const southIndex = gymNames.indexOf(GYM_SOUTH);
    const cityIndex = gymNames.indexOf(GYM_CITY);
    expect(southIndex).toBeGreaterThanOrEqual(0);
    expect(cityIndex).toBeGreaterThan(southIndex);

    // Radio 10 km: la raid del centro (~16 km) sale del resultado (se espera el refetch).
    await selectRadius(page, "raid-radius", 10);
    await expect(cityCard).toHaveCount(0, { timeout: 10_000 });
    await expect(southCard).toBeVisible();

    // Radio 25 km: ambas vuelven.
    await selectRadius(page, "raid-radius", 25);
    await expect(southCard).toBeVisible({ timeout: 10_000 });
    await expect(cityCard).toBeVisible({ timeout: 10_000 });
  });
});