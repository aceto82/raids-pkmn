import { Mock } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { PlatformLocation } from '@angular/common';

import { AuthNavigationService } from '@core/http/auth-navigation.service';
import { environment } from '@env/environment';

// jsdom no implementa la navegación y `window.location.assign` no es
// redefinible, así que el spec sustituye `window.location` por un fake cuyo
// `assign` registra los intentos de salida al login sin navegar.
const originalLocation = window.location;

describe('AuthNavigationService', () => {
  let service: AuthNavigationService;
  let pathname: string;
  let assignSpy: Mock;

  beforeEach(() => {
    pathname = '/';
    assignSpy = vi.fn();
    Object.defineProperty(window, 'location', {
      value: { assign: assignSpy },
      configurable: true,
      writable: true,
    });
    TestBed.configureTestingModule({
      providers: [
        {
          provide: PlatformLocation,
          useValue: {
            get pathname() {
              return pathname;
            },
          },
        },
      ],
    });
    service = TestBed.inject(AuthNavigationService);
  });

  afterEach(() => {
    Object.defineProperty(window, 'location', {
      value: originalLocation,
      configurable: true,
      writable: true,
    });
  });

  it('getLoginUrl devuelve la URL de login con el returnUrl del frontend', () => {
    expect(service.getLoginUrl()).toBe(
      `${environment.backendUrl}/oauth2/authorization/keycloak?returnUrl=${encodeURIComponent(environment.frontendUrl)}`,
    );
  });

  it('goToLogin redirige al login fuera de la vista pública', () => {
    pathname = '/raids';
    service.goToLogin();

    expect(assignSpy).toHaveBeenCalledTimes(1);
    expect(assignSpy).toHaveBeenCalledWith(service.getLoginUrl());
  });

  it('goToLogin no redirige en la vista pública de una raid', () => {
    // Los 401 de `/api/v1/me` (header) y del stream SSE son esperados sin
    // sesión: el visitante anónimo debe quedarse en la vista.
    pathname = '/raids/123e4567-e89b-12d3-a456-426614174000';
    service.goToLogin();

    expect(assignSpy).not.toHaveBeenCalled();
  });
});
