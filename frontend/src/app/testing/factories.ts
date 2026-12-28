import type { Gym, GymPageResponse } from '@features/gyms/models/gym';
import { type Raid, type RaidPage, toIsoWithOffset } from '@features/raids/models/raid';

/**
 * Factoría compartida de fixtures de test para los modelos de Raid y Gym
 * (change frontend-review-followups, decisión D4). Cada builder acepta
 * overrides parciales para que un test ajuste solo los campos que le
 * importan, sin copiar el fixture completo ni acoplar el contrato de datos
 * de una feature al spec de otra.
 */

type Overrides<T> = Partial<T>;

/** Gym con valores por defecto estables; `overrides` ajusta solo lo necesario. */
export function buildGym(overrides: Overrides<Gym> = {}): Gym {
  return {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
    status: 'ACTIVO',
    ...overrides,
  };
}

/** Raid con valores por defecto estables; `overrides` ajusta solo lo necesario. */
export function buildRaid(overrides: Overrides<Raid> = {}): Raid {
  return {
    id: 'raid-1',
    gym: buildGym(),
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic', 'fighting'],
    bossShiny: false,
    bossDark: true,
    sprites: { front_default: 'https://sprite/front.png', front_shiny: 'https://sprite/shiny.png' },
    level: { id: 'nivel-5', description: 'Nivel 5', icon: 'star', status: 'A' },
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: toIsoWithOffset(new Date(2026, 5, 27, 15, 30)),
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
    ...overrides,
  };
}

/** Página de raids con metadatos coherentes con `content`; `overrides` los ajusta. */
export function buildRaidPage(
  content: Raid[] = [buildRaid()],
  overrides: Overrides<RaidPage> = {},
): RaidPage {
  return {
    content,
    totalPages: 1,
    totalElements: content.length,
    pageNumber: 0,
    pageSize: 8,
    ...overrides,
  };
}

/** Página de gimnasios con metadatos coherentes con `content`; `overrides` los ajusta. */
export function buildGymPage(
  content: Gym[] = [buildGym()],
  overrides: Overrides<GymPageResponse> = {},
): GymPageResponse {
  return {
    content,
    totalPages: 1,
    totalElements: content.length,
    pageNumber: 0,
    pageSize: 8,
    ...overrides,
  };
}
