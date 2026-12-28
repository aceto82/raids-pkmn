import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpResourceRequest } from '@angular/common/http';
import { Observable } from 'rxjs';

import { environment } from '@env/environment';
import type {
  UserProfile,
  UserProfileUpdateRequest,
} from '@features/user-profile/models/user-profile';

/**
 * Servicio HTTP para el perfil del usuario autenticado
 * (change user-profile-frontend-and-header-nav; API ya implementada en el
 * change backend add-user-profile).
 */
@Injectable({ providedIn: 'root' })
export class UserProfileService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.backendUrl;

  /**
   * Perfil propio (`GET /api/v1/users/me`): se expone como descriptor de
   * petición para que el componente lo lea con `httpResource()`, igual que
   * `GymsService.listGymsRequest`. Sin perfil guardado el backend responde 200
   * con ambos campos `null` y no persiste nada.
   */
  profileRequest(): HttpResourceRequest {
    return {
      url: `${this.baseUrl}/api/v1/users/me`,
      headers: { Accept: 'application/json' },
    };
  }

  /**
   * Actualiza el perfil con reemplazo completo de los dos campos opcionales:
   * la primera edición lo crea (upsert perezoso del backend) y las siguientes
   * lo actualiza. Un campo `null` queda «sin definir».
   */
  updateProfile(request: UserProfileUpdateRequest): Observable<UserProfile> {
    return this.http.patch<UserProfile>(`${this.baseUrl}/api/v1/users/me`, request);
  }
}
