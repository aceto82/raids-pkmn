import type { Page } from "@playwright/test";

import { BACKEND_URL } from "./raid-api";

/**
 * Crea una raid de prueba vía API (change add-geolocation-distance-filter).
 *
 * Más rápida y determinista que el formulario para los tests de cercanía: el
 * nivel se resuelve del catálogo (`/api/v1/levels`) y la hora cae dentro de la
 * ventana valida del backend [ahora, ahora+3h] (RaidService.MAX_SCHEDULE_AHEAD).
 * La limpieza se hace con `deleteRaidsByName` (gimnasio + jefe).
 */
export async function createRaidViaApi(
  page: Page,
  gymId: string,
  bossName = "Snorlax",
): Promise<void> {
  const levelsRes = await page.request.get(`${BACKEND_URL}/api/v1/levels`);
  if (!levelsRes.ok()) {
    throw new Error(`No se pudo consultar el catálogo de niveles (${levelsRes.status()}).`);
  }
  const levels = (await levelsRes.json()) as { id: string }[];
  const levelId = levels[0]?.id;
  if (!levelId) {
    throw new Error("El catálogo de niveles está vacío.");
  }

  const raidTime = new Date(Date.now() + 30 * 60 * 1000).toISOString();
  const res = await page.request.post(`${BACKEND_URL}/api/v1/raids`, {
    data: {
      gymId,
      bossId: 143,
      bossName,
      bossTypes: ["normal"],
      bossShiny: false,
      bossDark: false,
      levelId,
      gymColor: "yellow",
      weatherBoosted: false,
      round: 1,
      initialConfirmed: 1,
      raidTime,
    },
  });
  if (!res.ok()) {
    throw new Error(`No se pudo crear la raid de prueba (${res.status()}): ${await res.text()}`);
  }
}