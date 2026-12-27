import { Injectable, computed } from '@angular/core';
import { httpResource } from '@angular/common/http';

import { environment } from '@env/environment';

/** Respuesta de `GET /api/v1/me`: identidad y roles del usuario autenticado. */
export interface CurrentUser {
  username: string;
  roles: string[];
}

/**
 * Identidad del usuario autenticado (change gym-moderation-frontend).
 *
 * Carga `GET /api/v1/me` al crearse (change modernize-pre-signal-patterns: antes
 * un `Promise` manual con `subscribe`) y expone el resultado como signals; el
 * guard de rol y la navegación consultan este servicio para mostrar solo las
 * acciones del rol. Sin sesión (401 u otro error), el usuario queda `undefined`
 * y `ready` se considera resuelto: el guard decide con los datos disponibles.
 */
@Injectable({ providedIn: 'root' })
export class CurrentUserService {
  private readonly meResource = httpResource<CurrentUser>(() => ({
    url: `${environment.backendUrl}/api/v1/me`,
    method: 'GET' as const,
    headers: { Accept: 'application/json' },
  }));

  /**
   * Usuario actual resuelto, o `undefined` si no hay sesión o aún carga. Se consulta
   * `hasValue()` antes que `value()`: en estado de error (401 u otro fallo) leer
   * `value()` lanza, y el contrato del servicio es devolver `undefined` sin sesión.
   */
  readonly user = computed(() =>
    this.meResource.hasValue() ? this.meResource.value() : undefined,
  );
  readonly username = computed(() => this.user()?.username);
  readonly roles = computed<readonly string[]>(() => this.user()?.roles ?? []);
  // `/me` expone los roles sin el prefijo `ROLE_` (MeController lo retira), así
  // que el rol de realm ROLE_ADMIN llega como 'ADMIN'.
  readonly isAdmin = computed(() => this.roles().includes('ADMIN'));
  readonly loading = computed(() => this.meResource.isLoading());

  /**
   * Se resuelve cuando la carga inicial termina (con o sin sesión): sustituye al
   * `loaded` que antes era un `Promise` manual. `ready` se dispara una sola vez
   * porque solo cambia al salir de `loading`; el guard lo espera una única vez.
   */
  readonly ready = computed(() => !this.loading() && this.meResource.status() !== 'idle');
}
