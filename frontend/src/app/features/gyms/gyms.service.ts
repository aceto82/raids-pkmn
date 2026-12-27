import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResourceRequest } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '@env/environment';
import type { NearbyFilter } from '@core/geolocation/geolocation.service';
import { PAGE_SIZE, buildListParams } from '@core/http/list-params';
import type { Gym, GymStatus } from '@features/gyms/models/gym';

/**
 * Servicio HTTP para la API de gimnasios del backend.
 *
 * El listado se expone como descriptor de petición (`HttpResourceRequest`) en lugar
 * de `Observable`: `GymsComponent` lo lee con `httpResource()`, que se encarga de la
 * cancelación y la limpieza al destruir (change migrate-async-state-to-resource).
 */
@Injectable({ providedIn: 'root' })
export class GymsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista paginada de gimnasios con búsqueda opcional de texto y filtrado
   * opcional por ciudad (change paginate-gyms-list) o por cercanía
   * (change add-geolocation-distance-filter). El filtro de distancia es
   * excluyente con la ciudad: cuando está activo, `city` se omite.
   */
  listGymsRequest(
    page = 0,
    size = PAGE_SIZE,
    search?: string,
    city?: string,
    nearby?: NearbyFilter,
  ): HttpResourceRequest {
    return {
      url: `${this.baseUrl}/api/v1/gyms`,
      params: buildListParams({ page, size, search, city, nearby }),
    };
  }

  /**
   * Ciudades distintas del catálogo de gimnasios, ordenadas alfabéticamente
   * (change add-city-catalog-and-filters).
   */
  listCitiesRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/cities` };
  }

  /**
   * Gimnasios paginados creados por el usuario autenticado, con los filtros
   * opcionales combinables: ciudad (coincidencia exacta) y búsqueda sobre
   * nombre o dirección. La respuesta es `GymPageResponse`.
   */
  myGymsRequest(page = 0, size = PAGE_SIZE, filters: MyGymFilters = {}): HttpResourceRequest {
    return {
      url: `${this.baseUrl}/api/v1/gyms/mine`,
      params: buildListParams({ page, size, search: filters.search, city: filters.city }),
    };
  }

  /**
   * Ciudades distintas de los gimnasios creados por el usuario autenticado,
   * en cualquier estado, ordenadas alfabéticamente.
   */
  myCitiesRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/mine/cities` };
  }

  /**
   * Gimnasios paginados de la vista de administración, con los filtros opcionales
   * combinables: estado (ausente = todos los estados), ciudad (coincidencia
   * exacta) y búsqueda sobre nombre o dirección (change
   * admin-gyms-filters-and-pagination). La respuesta es `GymPageResponse`.
   */
  adminGymsRequest(page = 0, size = PAGE_SIZE, filters: AdminGymFilters = {}): HttpResourceRequest {
    let params = new HttpParams().set('page', page).set('size', size);
    if (filters.status) {
      params = params.set('status', filters.status);
    }
    if (filters.city) {
      params = params.set('city', filters.city);
    }
    if (filters.search) {
      params = params.set('search', filters.search);
    }
    return { url: `${this.baseUrl}/api/v1/gyms/admin`, params };
  }

  /**
   * Gimnasio por su id en cualquier estado (vía de administración): lo usa el
   * formulario de edición para precargarse, ya que el listado {@code /admin}
   * está paginado y no trae el catálogo completo.
   */
  adminGymRequest(id: string): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/admin/${id}` };
  }

  /**
   * Ciudades distintas de todos los gimnasios, sin importar su estado,
   * ordenadas alfabéticamente (vía de administración). A diferencia de
   * `listCitiesRequest`, que solo cubre los `ACTIVO` del catálogo público.
   */
  adminCitiesRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/admin/cities` };
  }

  /** Crea un gimnasio en estado PENDIENTE (cuota: 20 por día; 429 al excederla). */
  createGym(request: GymWriteRequest): Observable<Gym> {
    return this.http.post<Gym>(`${this.baseUrl}/api/v1/gyms`, request);
  }

  /** Cambia el estado de un gimnasio (administración). */
  changeStatus(id: string, status: GymStatus): Observable<Gym> {
    return this.http.put<Gym>(`${this.baseUrl}/api/v1/gyms/${id}/status`, { status });
  }

  /** Edita los campos de un gimnasio (administración). */
  updateGym(id: string, request: GymWriteRequest): Observable<Gym> {
    return this.http.put<Gym>(`${this.baseUrl}/api/v1/gyms/${id}`, request);
  }
}

/** Filtros opcionales del listado de gimnasios propios (Mis gyms). */
export interface MyGymFilters {
  /** Ciudad con coincidencia exacta; ausente, sin filtro de ciudad. */
  city?: string;
  /** Término de búsqueda sobre nombre o dirección; ausente, sin búsqueda. */
  search?: string;
}

/** Filtros opcionales del listado de gimnasios de la vista de administración. */
export interface AdminGymFilters {
  /** Estado de moderación; ausente, el listado incluye todos los estados. */
  status?: GymStatus;
  /** Ciudad con coincidencia exacta; ausente, sin filtro de ciudad. */
  city?: string;
  /** Término de búsqueda sobre nombre o dirección; ausente, sin búsqueda. */
  search?: string;
}

/** Cuerpo de creación/edición de un gimnasio. */
export interface GymWriteRequest {
  name: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
}
