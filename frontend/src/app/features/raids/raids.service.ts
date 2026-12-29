import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpResourceRequest } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '@env/environment';
import type { NearbyFilter } from '@core/geolocation/geolocation.service';
import { buildListParams } from '@core/http/list-params';
import type { Raid, RaidCreateRequest } from '@features/raids/models/raid';

/**
 * Servicio HTTP para la API de raids del backend
 * (change add-raid-persistence-and-realtime).
 */
@Injectable({ providedIn: 'root' })
export class RaidsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Raids activas (hora establecida + 20 minutos posterior a ahora) paginadas
   * en servidor (change unify-naming-and-harden-raids). Se expone como descriptor
   * de petición para que `RaidsComponent` lo lea con `httpResource()` (change
   * migrate-async-state-to-resource). El filtro de cercanía es excluyente con la
   * ciudad: cuando está activo, `city` se omite (change add-geolocation-distance-filter).
   */
  listRaidsRequest(
    page: number,
    size: number,
    city?: string,
    nearby?: NearbyFilter,
  ): HttpResourceRequest {
    return {
      url: `${this.baseUrl}/api/v1/raids`,
      params: buildListParams({ page, size, city, nearby }),
    };
  }

  /**
   * Detalle público de una raid por id (change add-public-raid-share-view):
   * endpoint accesible sin sesión, con los indicadores de usuario actual en
   * falso. Se expone como descriptor para leerlo con `httpResource()` desde la
   * vista pública; 404 si la raid no existe o ya no está activa.
   */
  getRaidRequest(raidId: string): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/raids/${raidId}` };
  }

  /**
   * URL compartible con OpenGraph de una raid (backend `/r/{id}`), la que se
   * difunde en redes sociales.
   */
  shareUrl(raidId: string): string {
    return `${this.baseUrl}/r/${raidId}`;
  }

  /**
   * Ciudades distintas del catálogo de gimnasios, ordenadas alfabéticamente
   * (change add-city-catalog-and-filters).
   */
  listCitiesRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/gyms/cities` };
  }

  /**
   * Publica una raid. El backend responde 400 si la hora queda fuera de la
   * ventana [ahora, ahora+3h] validada contra su reloj.
   */
  createRaid(request: RaidCreateRequest): Observable<Raid> {
    return this.http.post<Raid>(`${this.baseUrl}/api/v1/raids`, request);
  }

  /** Confirma la asistencia del usuario a una raid activa (idempotente). */
  confirmAttendance(raidId: string): Observable<Raid> {
    return this.http.post<Raid>(`${this.baseUrl}/api/v1/raids/${raidId}/confirm`, {});
  }

  /** Quita la confirmación de asistencia del usuario (idempotente). */
  unconfirmAttendance(raidId: string): Observable<Raid> {
    return this.http.delete<Raid>(`${this.baseUrl}/api/v1/raids/${raidId}/confirm`);
  }

  /** Elimina la raid y sus confirmaciones (solo el creador). */
  deleteRaid(raidId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/api/v1/raids/${raidId}`);
  }
}
