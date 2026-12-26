import { Mock } from 'vitest';
import { Injector, runInInjectionContext } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpRequest, HttpResponse, HttpErrorResponse, HttpHandlerFn } from '@angular/common/http';
import { of, throwError, firstValueFrom } from 'rxjs';

import { authInterceptor } from './auth.interceptor';
import { AuthNavigationService } from '@core/http/auth-navigation.service';

describe('authInterceptor', () => {
  let goToLogin: Mock;

  beforeEach(() => {
    // El interceptor obtiene el servicio vía `inject()` (contexto de inyección),
    // así que el spy se provee por DI en lugar de sustituir una función de módulo.
    goToLogin = vi.fn();
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthNavigationService,
          useValue: { goToLogin } as unknown as AuthNavigationService,
        },
      ],
    });
  });

  const request = () => new HttpRequest('GET', '/api/v1/gyms');

  /** Invoca el interceptor en un contexto de inyección con el spy proveído. */
  const invoke = (next: HttpHandlerFn): Promise<unknown> => {
    const injector = TestBed.inject(Injector);
    return runInInjectionContext(injector, () => firstValueFrom(authInterceptor(request(), next)));
  };

  it('redirige al login y propaga el error 401 al canal de error', async () => {
    const error = new HttpErrorResponse({ status: 401, statusText: 'Unauthorized' });

    let caught: unknown;
    try {
      await invoke(() => throwError(() => error));
    } catch (e) {
      caught = e;
    }

    // El error llega por el canal de error (no como valor de éxito) y la redirección
    // al login se ejecuta igualmente (F2 del informe 2026-12-16).
    expect(caught).toBe(error);
    expect(goToLogin).toHaveBeenCalled();
  });

  it('no redirige cuando la respuesta no es 401', async () => {
    const error = new HttpResponse({ status: 500, statusText: 'Server Error' });

    let caught: unknown;
    try {
      await invoke(() => throwError(() => error));
    } catch (e) {
      caught = e;
    }
    expect(caught).toBe(error);
    expect(goToLogin).not.toHaveBeenCalled();
  });

  it('propaga el error cuando no es 401', async () => {
    const error = new Error('boom');

    let caught: unknown;
    try {
      await invoke(() => throwError(() => error));
    } catch (e) {
      caught = e;
    }
    expect(caught).toBe(error);
    expect(goToLogin).not.toHaveBeenCalled();
  });

  it('delega la petición cuando no hay error', async () => {
    const response = new HttpResponse({ status: 200, body: 'ok' });

    const result = await invoke(() => of(response));

    expect(result).toBe(response);
    expect(goToLogin).not.toHaveBeenCalled();
  });
});
