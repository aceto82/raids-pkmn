import { HttpRequest, HttpResponse, HttpHandlerFn, HttpEvent } from '@angular/common/http';
import { of, firstValueFrom } from 'rxjs';

import { credentialsInterceptor } from './credentials.interceptor';

describe('credentialsInterceptor', () => {
  it('clona la petición marcándola con withCredentials sin mutar la original', async () => {
    const request = new HttpRequest('GET', '/api/v1/gyms');
    let cloned: HttpRequest<unknown> | undefined;
    const next: HttpHandlerFn = (req) => {
      cloned = req;
      return of(new HttpResponse({ status: 200, body: 'ok' }));
    };

    const result: HttpEvent<unknown> = await firstValueFrom(credentialsInterceptor(request, next));

    expect(cloned).toBeDefined();
    expect(cloned?.withCredentials).toBeTruthy();
    expect(cloned?.url).toBe('/api/v1/gyms');
    // El interceptor clona: la petición original no se modifica.
    expect(cloned).not.toBe(request);
    expect(request.withCredentials).toBeFalsy();
    expect(result).toBeInstanceOf(HttpResponse);
  });
});
