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
}

export interface GymPageResponse {
  content: Gym[];
  totalPages: number;
  totalElements: number;
  pageNumber: number;
  pageSize: number;
}
