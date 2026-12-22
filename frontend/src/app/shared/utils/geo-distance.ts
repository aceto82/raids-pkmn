/**
 * Distancia entre dos puntos sobre la Tierra con la fórmula de Haversine
 * (change add-geolocation-distance-filter). Equivale a la expresión JPQL del
 * backend (`GeoDistance`): el modelo esférico tiene un error <0.5 %, irrelevante
 * a los radios de 10–55 km del filtro de cercanía.
 */

/** Radio medio de la Tierra en km (mismo valor que usa el backend). */
const EARTH_RADIUS_KM = 6371;

const toRadians = (degrees: number): number => (degrees * Math.PI) / 180;

/**
 * Distancia en kilómetros entre dos coordenadas decimales.
 *
 * @param latitude1 latitud del primer punto en grados decimales
 * @param longitude1 longitud del primer punto en grados decimales
 * @param latitude2 latitud del segundo punto en grados decimales
 * @param longitude2 longitud del segundo punto en grados decimales
 */
export function haversineKm(
  latitude1: number,
  longitude1: number,
  latitude2: number,
  longitude2: number,
): number {
  const deltaLatitude = toRadians(latitude2 - latitude1);
  const deltaLongitude = toRadians(longitude2 - longitude1);
  const a =
    Math.sin(deltaLatitude / 2) ** 2 +
    Math.cos(toRadians(latitude1)) *
      Math.cos(toRadians(latitude2)) *
      Math.sin(deltaLongitude / 2) ** 2;
  return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
}

/**
 * Formatea una distancia en kilómetros para mostrarla en las tarjetas con 1
 * decimal y separador decimal local (p. ej. `3,2 km`).
 */
export function formatDistanceKm(kilometers: number): string {
  return `${kilometers.toFixed(1).replace('.', ',')} km`;
}
