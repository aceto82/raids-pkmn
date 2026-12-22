import { Injectable } from '@angular/core';

/** Ubicación del dispositivo obtenida del navegador (lat/lng en grados decimales). */
export interface GeoPosition {
  latitude: number;
  longitude: number;
}

/**
 * Parámetros del filtro de cercanía que viajan en las peticiones de listados
 * (`lat`, `lng` y `radiusKm`; el backend los valida como all-or-nothing).
 */
export interface NearbyFilter {
  lat: number;
  lng: number;
  radiusKm: number;
}

/**
 * Envuelve la API de geolocalización del navegador
 * (change add-geolocation-distance-filter).
 *
 * Convierte `getCurrentPosition` (callback) en promesa y centraliza la detección
 * de disponibilidad: la geolocalización requiere contexto seguro (HTTPS o
 * `localhost`), así que fuera de él el servicio se declara no soportado y no se
 * intenta obtener la ubicación (requisito "Geolocalización no disponible").
 */
@Injectable({ providedIn: 'root' })
export class GeolocationService {
  /** Opciones de la petición de posición: precisión alta con tope de espera. */
  static readonly POSITION_OPTIONS: PositionOptions = {
    enableHighAccuracy: true,
    timeout: 10_000,
    maximumAge: 60_000,
  };

  /**
   * Indica si la geolocalización puede intentarse: la API existe y el contexto
   * es seguro. Se evalúa en cada llamada porque el estado del navegador no es
   * señal reactiva.
   */
  isSupported(): boolean {
    return (
      typeof navigator !== 'undefined' &&
      !!navigator.geolocation &&
      typeof window !== 'undefined' &&
      window.isSecureContext
    );
  }

  /**
   * Resuelve con la posición actual o rechaza con el `GeolocationPositionError`
   * del navegador (código 1 = permiso denegado).
   */
  getCurrentPosition(): Promise<GeoPosition> {
    if (!this.isSupported()) {
      return Promise.reject(new Error('La geolocalización no está disponible en este contexto'));
    }
    return new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(
        (position) =>
          resolve({
            latitude: position.coords.latitude,
            longitude: position.coords.longitude,
          }),
        (error) => reject(error),
        GeolocationService.POSITION_OPTIONS,
      );
    });
  }
}
