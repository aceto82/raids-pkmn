import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '@env/environment';
import type { UserProfile } from '@features/user-profile/models/user-profile';
import { UserProfileService } from './user-profile.service';

describe('UserProfileService', () => {
  let service: UserProfileService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(UserProfileService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('profileRequest describe el GET /api/v1/users/me con Accept JSON', () => {
    const descriptor = service.profileRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/users/me`);
    // Sin método ni parámetros: el recurso asume GET y la petición la
    // materializa `httpResource()` en el componente, no el servicio.
    expect(descriptor.method).toBeUndefined();
    expect(descriptor.params).toBeUndefined();
    expect(descriptor.headers).toEqual({ Accept: 'application/json' });
  });

  it('profileRequest no incluye ningún identificador de usuario en la URL', () => {
    const descriptor = service.profileRequest();

    // La identidad sale de la sesión: el descriptor solo apunta a `/users/me`,
    // sin id de usuario en la ruta ni en los parámetros.
    expect(descriptor.url.endsWith('/users/me')).toBe(true);
    expect(descriptor.params).toBeUndefined();
  });

  it('updateProfile envía PATCH con el reemplazo completo de los dos campos', () => {
    const profile: UserProfile = { preferredCity: 'Bucaramanga', team: 'red' };

    service.updateProfile({ preferredCity: 'Bucaramanga', team: 'red' }).subscribe();

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/users/me`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ preferredCity: 'Bucaramanga', team: 'red' });
    req.flush(profile);
  });

  it('updateProfile envía null en los campos sin definir', () => {
    service.updateProfile({ preferredCity: null, team: null }).subscribe();

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/users/me`);
    expect(req.request.body).toEqual({ preferredCity: null, team: null });
    req.flush({ preferredCity: null, team: null });
  });
});
