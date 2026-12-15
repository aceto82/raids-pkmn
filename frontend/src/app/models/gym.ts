export interface GpsCoordinates {
  latitude: number;
  longitude: number;
}

export interface Gym {
  id: number;
  name: string;
  address: string;
  city: string;
  raidLevel: number;
  coordinates: GpsCoordinates;
}

export interface GymPageResponse {
  content: Gym[];
  totalPages: number;
  totalElements: number;
  pageNumber: number;
  pageSize: number;
}
