import type { Gym } from '@features/gyms/models/gym';
import type { Level } from '@features/levels/models/level';
import type { PokemonSprites } from '@features/pokemons/models/pokemon';
import type { GymColor } from '@features/raid-form/models/raid-form';

/**
 * Raid tal como la devuelve el backend (GET /api/v1/raids,
 * change add-raid-persistence-and-realtime).
 */
export interface Raid {
  id: string;
  gym: Gym;
  bossId: number;
  bossName: string;
  bossTypes: string[];
  bossShiny: boolean;
  bossDark: boolean;
  /** Sprites oficiales del jefe, normal y shiny (null si no está en el catálogo). */
  sprites: PokemonSprites | null;
  level: Level | null;
  gymColor: GymColor;
  weatherBoosted: boolean;
  round: number;
  /** Instante absoluto de la raid en ISO-8601 con offset. */
  raidTime: string;
  /** initial_confirmed más las confirmaciones hechas en la app. */
  confirmedCount: number;
  /** Si el usuario actual confirmó asistencia. */
  confirmedByMe: boolean;
  /** Si el usuario actual es el creador y puede eliminar la raid. */
  canDelete: boolean;
  /** preferred_username de quien publicó la raid. */
  createdBy: string;
  /**
   * Distancia al punto del filtro de cercanía en km, con 1 decimal
   * (change add-geolocation-distance-filter). Presente solo cuando el filtro
   * de distancia está activo; ausente en el resto de consultas.
   */
  distanceKm?: number | null;
}

/**
 * Cuerpo de POST /api/v1/raids. `raidTime` viaja en ISO-8601 con el offset de
 * la zona horaria del cliente; el backend lo valida contra su propio reloj.
 */
export interface RaidCreateRequest {
  gymId: string;
  bossId: number;
  bossName: string;
  bossTypes: string[];
  bossShiny: boolean;
  bossDark: boolean;
  levelId: string;
  gymColor: GymColor;
  weatherBoosted: boolean;
  round: number;
  initialConfirmed: number;
  raidTime: string;
}

/**
 * Página paginada de raids activas con sus metadatos planos, en el mismo shape
 * que la paginación de gimnasios (change unify-naming-and-harden-raids).
 */
export interface RaidPage {
  content: Raid[];
  totalPages: number;
  totalElements: number;
  pageNumber: number;
  pageSize: number;
}

/** Eventos en tiempo real del stream SSE del backend. */
export type RaidRealtimeEvent =
  | { type: 'raid_created'; data: Raid }
  | { type: 'raid_attendance_changed'; data: { raidId: string; confirmedCount: number } }
  | { type: 'raid_deleted'; data: { raidId: string } };

/**
 * Serializa una Date local a ISO-8601 con el offset de la zona horaria del
 * cliente (p. ej. `2026-06-27T15:30:00-05:00`), el formato que espera el
 * backend para `raidTime`.
 */
export function toIsoWithOffset(date: Date): string {
  const pad = (n: number): string => String(n).padStart(2, '0');
  const offsetMinutes = -date.getTimezoneOffset();
  const sign = offsetMinutes >= 0 ? '+' : '-';
  const absolute = Math.abs(offsetMinutes);
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}:00` +
    `${sign}${pad(Math.floor(absolute / 60))}:${pad(absolute % 60)}`
  );
}
