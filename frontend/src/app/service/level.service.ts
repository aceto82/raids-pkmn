import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Level } from '../models/level';

/**
 * Servicio HTTP para la API de niveles de incursión del backend.
 */
@Injectable({ providedIn: 'root' })
export class LevelService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista los niveles de incursión disponibles.
   */
  getLevels(): Observable<Level[]> {
    return this.http.get<Level[]>(`${this.baseUrl}/api/v1/levels`);
  }
}
