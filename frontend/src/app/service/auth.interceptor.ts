import { HttpInterceptorFn, HttpHandlerFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';

import { environment } from '../../environments/environment';

/**
 * Devuelve la URL de login del backend (Keycloak) con el frontend como `returnUrl`.
 *
 * La función es pura para facilitar la cobertura unitaria; el interceptor la usa
 * para redirigir al login cuando una petición recibe una respuesta 401.
 */
export function getLoginUrl(): string {
  return `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(
    environment.frontendUrl,
  )}`;
}

/**
 * Navegación a login por defecto: asignación directa a `window.location.href`.
 */
function defaultNavigateToLogin(url: string): void {
  window.location.href = url;
}

/**
 * Función de navegación a login. Por defecto usa `window.location.href`.
 *
 * Se puede sustituir (vía `setNavigateToLogin`) en tests para evitar la
 * navegación real del navegador.
 */
let navigateToLogin: (url: string) => void = defaultNavigateToLogin;

/**
 * Sustituye la función de navegación a login. Se usa en tests.
 */
export function setNavigateToLogin(fn: (url: string) => void): void {
  navigateToLogin = fn;
}

/**
 * Restaura la navegación a login por defecto. Se usa en tests (tras `afterEach`)
 * para que el spy instalado no fugue a otros suites que compartan el módulo.
 */
export function resetNavigateToLogin(): void {
  navigateToLogin = defaultNavigateToLogin;
}

/**
 * Interceptor de autenticación.
 *
 * La sesión vive en el backend (cookie JSESSIONID, enviada vía `credentialsInterceptor`).
 * Este interceptor intercepta las respuestas 401 y redirige al login del backend:
 *
 *   {backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}
 *
 * El parámetro `returnUrl` hace que, tras autenticarse en Keycloak, el usuario
 * vuelva al frontend.
 */
export const authInterceptor: HttpInterceptorFn = (req, next: HttpHandlerFn) =>
  next(req).pipe(
    catchError((error: unknown) => {
      // Comprobamos el `status` en lugar de `instanceof HttpResponse` porque, en
      // algunos builds, el objeto de error es una instancia de una copia distinta
      // de la clase (duplicación de módulos), lo que haría fallar el `instanceof`.
      const status = (error as { status?: number })?.status;
      if (status === 401) {
        navigateToLogin(getLoginUrl());
      }
      // El error siempre se propaga al canal de error del llamador: la redirección
      // al login no debe enmascararlo como valor de éxito (F2 del informe 2026-12-16).
      return throwError(() => error);
    }),
  );
