import { Injectable } from '@angular/core';
import { HttpResourceRequest } from '@angular/common/http';

import { environment } from '../../environments/environment';

/**
 * Servicio HTTP para la API de niveles de incursión del backend.
 *
 * El catálogo se expone como descriptor de petición (`HttpResourceRequest`) en lugar
 * de `Observable`: `GymComponent` lo lee con `httpResource()`, que se encarga de la
 * cancelación y la limpieza al destruir (change migrate-async-state-to-resource).
 */
@Injectable({ providedIn: 'root' })
export class LevelService {
  private readonly baseUrl = environment.backendUrl;

  /**
   * Lista los niveles de incursión disponibles.
   */
  getLevelsRequest(): HttpResourceRequest {
    return { url: `${this.baseUrl}/api/v1/levels` };
  }
}
