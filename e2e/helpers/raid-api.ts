import type { Page } from "@playwright/test";

export const BACKEND_URL = process.env.E2E_BACKEND_URL ?? "http://localhost:8080";

/** Subconjunto de `RaidResponse` necesario para filtrar, borrar y obtener el id. */
export interface RaidSummary {
  id: string;
  bossName: string;
  gym: { name: string } | null;
}

/**
 * Lista las raids activas vía API. Best-effort: devuelve `[]` si la petición
 * falla (la limpieza nunca debe enmascarar el fallo del test).
 *
 * Se apoya en `page.request`, que comparte las cookies del contexto de navegador
 * (sesión del backend), por lo que las llamadas van autenticadas sin token.
 */
async function listRaids(page: Page): Promise<RaidSummary[]> {
  const res = await page.request.get(`${BACKEND_URL}/api/v1/raids`, {
    params: { page: 0, size: 50 },
  });
  if (!res.ok()) {
    return [];
  }
  const body = (await res.json()) as { content?: RaidSummary[] };
  return body.content ?? [];
}

/** Busca una raid activa por gimnasio + jefe; `null` si no existe. */
export async function findRaidByName(
  page: Page,
  gymName: string,
  bossName: string,
): Promise<RaidSummary | null> {
  const raids = await listRaids(page);
  return raids.find((r) => r.gym?.name === gymName && r.bossName === bossName) ?? null;
}

/**
 * Borra por API las raids activas de un gimnasio + jefe concretos.
 *
 * Sirve de limpieza tras fallos parciales: una corrida que no llegó a borrar su
 * raid por la UI no debe ensuciar la siguiente (idempotencia). Debe invocarse con
 * el contexto del CREADOR (el borrado de una raid ajena devuelve 403).
 */
export async function deleteRaidsByName(
  page: Page,
  gymName: string,
  bossName: string,
): Promise<number> {
  const raids = await listRaids(page);
  let deleted = 0;
  for (const raid of raids) {
    if (raid.gym?.name === gymName && raid.bossName === bossName) {
      const del = await page.request.delete(`${BACKEND_URL}/api/v1/raids/${raid.id}`);
      if (del.ok()) {
        deleted += 1;
      }
    }
  }
  return deleted;
}