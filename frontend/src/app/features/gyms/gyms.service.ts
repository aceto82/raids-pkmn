import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResourceRequest } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '@env/environment';
import type { NearbyFilter } from '@core/geolocation/geolocation.service';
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
    size = 8,
    search?: string,
    city?: string,
    nearby?: NearbyFilter,
  ): HttpResourceRequest {
    let params = new HttpParams().set('page', page).set('size', size);
    if (search) {
      params = params.set('search', search);
    }
    if (nearby) {
      params = params
        .set('lat', nearby.lat)
        .set('lng', nearby.lng)
        .set('radiusKm', nearby.radiusKm);
    } else if (city) {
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

  /** Gimnasios creados por el usuario autenticado, en cualquier estado. */
  myGymsRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/mine` };
  }

  /** Gimnasios con el estado dado (administración); sin estado, todos. */
  adminGymsRequest(status?: GymStatus): HttpResourceRequest {
    const params = status ? new HttpParams().set('status', status) : undefined;
    return { url: `${this.baseUrl}/api/v1/gyms/admin`, params };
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

/** Cuerpo de creación/edición de un gimnasio. */
export interface GymWriteRequest {
  name: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
}
