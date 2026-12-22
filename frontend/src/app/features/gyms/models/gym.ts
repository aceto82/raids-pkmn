export interface GpsCoordinates {
  latitude: number;
  longitude: number;
}

export interface Gym {
  /** Identificador UUID asignado por la base de datos (change migrate-gyms-to-postgres). */
  id: string;
  name: string;
  address: string;
  city: string;
  coordinates: GpsCoordinates;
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
