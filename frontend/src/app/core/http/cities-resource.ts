import { HttpResourceRef } from '@angular/common/http';
import { computed } from '@angular/core';

/**
 * Derivaciones compartidas del recurso de ciudades de los listados de gimnasios
 * y raids (change deduplicate-raids-gyms-listings): ambos pantallas consultaban
 * el mismo endpoint (`GET /api/v1/gyms/cities`) con el mismo guard de error y
 * el mismo código de lista vacía. Recibe el `HttpResourceRef` ya creado en
 * contexto de inyección del componente (como el `httpResource` que sustituye).
 */
export function deriveCities(resource: HttpResourceRef<string[] | undefined>): {
  /** Ciudades del catálogo; lista vacía en error (el guard evita `value()` en ese estado). */
  cities: () => string[];
  /** `true` cuando la carga de ciudades falló; el template muestra el aviso de error. */
  citiesError: () => boolean;
} {
  const citiesError = computed(() => resource.status() === 'error');
  // En error, `value()` lanzaría: se devuelve vacío y `citiesError` avisa.
  const cities = computed<string[]>(() => (citiesError() ? [] : (resource.value() ?? [])));
  return { cities, citiesError };
}
