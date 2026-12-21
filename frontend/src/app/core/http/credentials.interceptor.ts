import { HttpInterceptorFn, HttpRequest } from '@angular/common/http';

/**
 * Interceptor de credenciales.
 *
 * El backend usa sesión por cookie (JSESSIONID). Este interceptor clona cada
 * petición marcándola con `withCredentials: true` para que el navegador envíe la
 * cookie en las peticiones cross-origin (localhost:4200 -> localhost:8080).
 */
export const credentialsInterceptor: HttpInterceptorFn = (req: HttpRequest<unknown>, next) =>
  next(req.clone({ withCredentials: true }));
