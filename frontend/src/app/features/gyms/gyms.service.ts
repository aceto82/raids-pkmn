import { Injectable } from '@angular/core';
import { HttpParams, HttpResourceRequest } from '@angular/common/http';

import { environment } from '@env/environment';

/**
 * Servicio HTTP para la API de gimnasios del backend.
 *
 * El listado se expone como descriptor de petición (`HttpResourceRequest`) en lugar
 * de `Observable`: `GymsComponent` lo lee con `httpResource()`, que se encarga de la
 * cancelación y la limpieza al destruir (change migrate-async-state-to-resource).
 */
@Injectable({ providedIn: 'root' })
export class GymsService {
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista paginada de gimnasios con búsqueda opcional de texto y filtrado
   * opcional por ciudad (change paginate-gyms-list).
   */
  listGymsRequest(page = 0, size = 8, search?: string, city?: string): HttpResourceRequest {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    if (city) {
      params = params.set('city', city);
    }
    return { url: `${this.baseUrl}/api/v1/gyms`, params };
  }

  /**
   * Ciudades distintas del catálogo de gimnasios, ordenadas alfabéticamente
   * (change add-city-catalog-and-filters).
   */
  listCitiesRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/cities` };
  }
}
