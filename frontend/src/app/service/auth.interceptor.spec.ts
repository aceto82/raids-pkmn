import { HttpRequest, HttpResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { firstValueFrom } from 'rxjs';

import { authInterceptor, getLoginUrl, setNavigateToLogin } from './auth.interceptor';
import { environment } from '../../environments/environment';

describe('authInterceptor', () => {
  let capturedUrl: string | null;

  beforeEach(() => {
    capturedUrl = null;
    setNavigateToLogin((url) => {
      capturedUrl = url;
    });
  });

  const request = () => new HttpRequest('GET', '/api/v1/gyms');

  it('redirige al login cuando la respuesta es 401', async () => {
    const next = () =>
      throwError(() => new HttpResponse({ status: 401, statusText: 'Unauthorized' }));

    const result = await firstValueFrom(authInterceptor(request(), next));

    expect(result).toBeInstanceOf(HttpResponse);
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
