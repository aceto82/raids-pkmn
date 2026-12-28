import { ApplicationConfig, provideZonelessChangeDetection } from '@angular/core';
import { provideRouter, withPreloading } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';

import { authInterceptor } from '@core/http/auth.interceptor';
import { credentialsInterceptor } from '@core/http/credentials.interceptor';
import { MainRoutesPreloadStrategy } from './main-routes-preload.strategy';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZonelessChangeDetection(),
    // Precarga de las rutas lazy alcanzables sin guard (change
    // frontend-review-followups, D3): `admin` y `formato` quedan fuera por sus guards.
    provideRouter(routes, withPreloading(MainRoutesPreloadStrategy)),
    // El backend usa sesión por cookie JSESSIONID. `credentialsInterceptor` envía la
    // cookie en las peticiones cross-origin; `authInterceptor` maneja las 401.
    provideHttpClient(withInterceptors([credentialsInterceptor, authInterceptor])),
  ],
};
