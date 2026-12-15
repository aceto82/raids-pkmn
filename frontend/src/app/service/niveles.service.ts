import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Nivel } from '../models/nivel';

/**
 * Servicio HTTP para la API de niveles de incursión del backend.
 */
@Injectable({ providedIn: 'root' })
export class NivelesService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista los niveles de incursión disponibles.
   */
  getNiveles(): Observable<Nivel[]> {
    return this.http.get<Nivel[]>(`${this.baseUrl}/api/v1/niveles`);
  }
}
