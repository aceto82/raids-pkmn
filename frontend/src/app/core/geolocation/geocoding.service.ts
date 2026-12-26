import { Injectable } from '@angular/core';

export interface GeocodedAddress {
  /** Calle + número (con distrito si viene). */
  address: string;
  /** Ciudad (city/town/village de Nominatim). */
  city: string;
}

interface NominatimResponse {
  address?: {
    road?: string;
    house_number?: string;
    suburb?: string;
    city?: string;
    town?: string;
    village?: string;
  };
}

/**
 * Geocodificación inversa con Nominatim (OpenStreetMap).
 *
 * Convierte una coordenada en dirección y ciudad. Respeta la política de uso
 * de Nominatim (máx. ~1 petición/segundo): el llamante aplica debounce y
 * solo consulta al fijar la coordenada. Sin respuesta válida, resuelve `null`.
 *
 * El `signal` opcional permite cancelar la petición (p. ej. al destruir el
 * llamante o al fijar una coordenada nueva): un abort resuelve `null`.
 */
@Injectable({ providedIn: 'root' })
export class GeocodingService {
  async reverseGeocode(
    latitude: number,
    longitude: number,
    signal?: AbortSignal,
  ): Promise<GeocodedAddress | null> {
    try {
      const response = await fetch(
        `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${latitude}&lon=${longitude}&zoom=18&addressdetails=1`,
        { headers: { Accept: 'application/json' }, signal },
      );
      if (!response.ok) return null;
      const data = (await response.json()) as NominatimResponse;
      const address = data.address;
      if (!address) return null;
      const street = [address.road, address.house_number].filter(Boolean).join(' ');
      const line = [street, address.suburb].filter(Boolean).join(', ');
      const city = address.city ?? address.town ?? address.village;
      if (!line || !city) return null;
      return { address: line, city };
    } catch {
      return null;
    }
  }
}
