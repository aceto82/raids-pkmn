import { HttpParams } from '@angular/common/http';
import type { NearbyFilter } from '@core/geolocation/geolocation.service';

/**
 * Tamaño de página de los listados paginados en servidor (gimnasios y raids):
 * compartido para que ambos listados muestren la misma densidad (change
 * deduplicate-raids-gyms-listings, antes `PAGE_SIZE = 8` duplicado en
 * `RaidsComponent` y `GymsComponent` y como default de `GymsService`).
 */
export const PAGE_SIZE = 8;

/**
 * Construcción de los parámetros de un listado paginado, compartida por
 * `GymsService.listGymsRequest` y `RaidsService.listRaidsRequest` (change
 * deduplicate-raids-gyms-listings). La regla de exclusividad se conserva:
 * cuando hay filtro de cercanía, la ciudad se omite (la cercanía es excluyente
 * con la ciudad en el backend).
 */
export function buildListParams(params: {
  page: number;
  size: number;
  search?: string;
  city?: string;
  nearby?: NearbyFilter | null;
}): HttpParams {
  let result = new HttpParams().set('page', params.page).set('size', params.size);
  if (params.search) {
    result = result.set('search', params.search);
  }
  if (params.nearby) {
    result = result
      .set('lat', params.nearby.lat)
      .set('lng', params.nearby.lng)
      .set('radiusKm', params.nearby.radiusKm);
  } else if (params.city) {
    result = result.set('city', params.city);
  }
  return result;
}
