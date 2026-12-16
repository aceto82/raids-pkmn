import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Gym, GymPageResponse } from '../models/gym';

/**
 * Servicio HTTP para la API de gimnasios del backend.
 */
@Injectable({ providedIn: 'root' })
export class GymsService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista paginada de gimnasios con búsqueda opcional de texto y filtrado
   * opcional por ciudad (change paginate-gyms-list).
   */
  listGyms(page = 0, size = 8, search?: string, city?: string): Observable<GymPageResponse> {
    const params: { page: number; size: number; search?: string; city?: string } = { page, size };
    if (search) {
      params.search = search;
    }
    if (city) {
      params.city = city;
    }
    return this.http.get<GymPageResponse>(`${this.baseUrl}/api/v1/gyms`, { params });
  }

  /**
   * Detalle de un gimnasio por su ID.
   */
  getGym(id: number): Observable<Gym> {
    return this.http.get<Gym>(`${this.baseUrl}/api/v1/gyms/${id}`);
  }
}
