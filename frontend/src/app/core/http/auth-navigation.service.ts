import { inject, Injectable } from '@angular/core';
import { PlatformLocation } from '@angular/common';

import { environment } from '@env/environment';
import { isPublicRaidPath } from '@core/routing/public-raid-route';

/**
 * Navegación al login del backend (Keycloak).
 *
 * Centraliza la URL de login y la redirección (change harden-frontend-open-findings,
 * hallazgo 22): antes vivían como variables mutables a nivel de módulo en
 * `auth.interceptor.ts`, intercambiables solo desde tests. Al ser un servicio
 * inyectable, el interceptor de autenticación y el stream SSE (salida ante 401)
 * comparten el mismo mecanismo y los tests proveen un spy vía `providers` en lugar
 * de sustituir funciones de módulo.
 */
@Injectable({ providedIn: 'root' })
export class AuthNavigationService {
  private readonly platformLocation = inject(PlatformLocation);

  /**
   * URL de login del backend con el frontend como `returnUrl`: tras autenticarse
   * en Keycloak, el usuario vuelve al frontend.
   */
  getLoginUrl(): string {
    return `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(
      environment.frontendUrl,
    )}`;
  }

  /**
   * Redirige el navegador al login del backend. En la vista pública de una raid
   * (`/raids/:id`) no redirige: esa ruta no requiere sesión y los 401 esperados
   * del header (`GET /api/v1/me`) y del stream SSE no deben expulsar al
   * visitante anónimo (change add-public-raid-share-view).
   *
   * La comprobación usa el `pathname` real del navegador y no `router.url`:
   * en el bootstrap, cuando el header y el stream disparan sus primeros 401,
   * la navegación inicial aún no se ha resuelto y `router.url` sigue siendo
   * `/`. `PlatformLocation` refleja la URL cargada desde el primer render.
   */
  goToLogin(): void {
    if (isPublicRaidPath(this.platformLocation.pathname)) {
      return;
    }
    window.location.assign(this.getLoginUrl());
  }
}
