import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';

import { authInterceptor } from './service/auth.interceptor';
import { credentialsInterceptor } from './service/credentials.interceptor';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes),
    // El backend usa sesión por cookie JSESSIONID. `credentialsInterceptor` envía la
    // cookie en las peticiones cross-origin; `authInterceptor` maneja las 401.
    provideHttpClient(withInterceptors([credentialsInterceptor, authInterceptor])),
  ],
};
