import { HttpRequest, HttpResponse, HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { firstValueFrom } from 'rxjs';

import {
  authInterceptor,
  getLoginUrl,
  resetNavigateToLogin,
  setNavigateToLogin,
} from './auth.interceptor';
import { environment } from '../../environments/environment';

describe('authInterceptor', () => {
  let capturedUrl: string | null;

  beforeEach(() => {
    capturedUrl = null;
    setNavigateToLogin((url) => {
      capturedUrl = url;
    });
  });

  afterEach(() => {
    // El spy vive en una variable de módulo del interceptor: sin restauración
    // fugaría a otros suites que compartan el módulo.
    resetNavigateToLogin();
  });

  const request = () => new HttpRequest('GET', '/api/v1/gyms');

  it('redirige al login y propaga el error 401 al canal de error', async () => {
    const error = new HttpErrorResponse({ status: 401, statusText: 'Unauthorized' });
    const next = () => throwError(() => error);

    let caught: unknown;
    try {
      await firstValueFrom(authInterceptor(request(), next));
    } catch (e) {
      caught = e;
    }

    // El error llega por el canal de error (no como valor de éxito) y la redirección
    // al login se ejecuta igualmente (F2 del informe 2026-12-16).
    expect(caught).toBe(error);
    expect(capturedUrl).toBe(getLoginUrl());
    expect(capturedUrl).toBe(
      `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(environment.frontendUrl)}`,
    );
  });

  it('no redirige cuando la respuesta no es 401', async () => {
    const error = new HttpResponse({ status: 500, statusText: 'Server Error' });
    const next = () => throwError(() => error);

    let caught: unknown;
    try {
      await firstValueFrom(authInterceptor(request(), next));
    } catch (e) {
      caught = e;
    }
    expect(caught).toBe(error);
    expect(capturedUrl).toBeNull();
  });

  it('propaga el error cuando no es 401', async () => {
    const error = new Error('boom');
    const next = () => throwError(() => error);

    let caught: unknown;
    try {
      await firstValueFrom(authInterceptor(request(), next));
    } catch (e) {
      caught = e;
    }
    expect(caught).toBe(error);
    expect(capturedUrl).toBeNull();
  });

  it('delega la petición cuando no hay error', async () => {
    const response = new HttpResponse({ status: 200, body: 'ok' });
    const next = () => of(response);

    const result = await firstValueFrom(authInterceptor(request(), next));

    expect(result).toBe(response);
    expect(capturedUrl).toBeNull();
  });

  describe('getLoginUrl', () => {
    it('devuelve la URL de login con el returnUrl del frontend', () => {
      expect(getLoginUrl()).toBe(
        `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(environment.frontendUrl)}`,
      );
    });
  });
});
