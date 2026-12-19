import { Injectable } from '@angular/core';

import { environment } from '../../environments/environment';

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
  /**
   * URL de login del backend con el frontend como `returnUrl`: tras autenticarse
   * en Keycloak, el usuario vuelve al frontend.
   */
  getLoginUrl(): string {
    return `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(
      environment.frontendUrl,
    )}`;
  }

  /** Redirige el navegador al login del backend. */
  goToLogin(): void {
    window.location.href = this.getLoginUrl();
  }
}
