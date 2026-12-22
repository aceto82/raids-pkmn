import { ApplicationConfig, provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';

import { authInterceptor } from '@core/http/auth.interceptor';
import { credentialsInterceptor } from '@core/http/credentials.interceptor';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZonelessChangeDetection(),
    provideRouter(routes),
    // El backend usa sesión por cookie JSESSIONID. `credentialsInterceptor` envía la
    // cookie en las peticiones cross-origin; `authInterceptor` maneja las 401.
    provideHttpClient(withInterceptors([credentialsInterceptor, authInterceptor])),
  ],
};
