export interface GpsCoordinates {
  latitude: number;
  longitude: number;
}

/** Estado de moderación del gimnasio (change gym-moderation-backend). */
export type GymStatus = 'PENDIENTE' | 'ACTIVO' | 'INACTIVO';

export interface Gym {
  /** Identificador UUID asignado por la base de datos (change migrate-gyms-to-postgres). */
  id: string;
  name: string;
  address: string;
  city: string;
  coordinates: GpsCoordinates;
  /** Estado de moderación; solo los `ACTIVO` aparecen en el catálogo público. */
  status: GymStatus;
  /** Usuario que creó el gimnasio; ausente en los precargados por migración. */
  createdBy?: string | null;
  /** Fecha de creación en ISO-8601; ausente en los precargados por migración. */
  createdAt?: string | null;
  /**
   * Distancia al punto del filtro de cercanía en km, con 1 decimal
   * (change add-geolocation-distance-filter). Presente solo cuando el filtro
   * de distancia está activo; ausente en el resto de consultas.
   */
  distanceKm?: number | null;
}

export interface GymPageResponse {
  content: Gym[];
  totalPages: number;
  totalElements: number;
  pageNumber: number;
  pageSize: number;
}
