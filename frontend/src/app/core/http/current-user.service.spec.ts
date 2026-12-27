import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';

import { environment } from '@env/environment';
import { CurrentUserService } from './current-user.service';

@Component({ selector: 'app-cu-probe', template: '{{ user()?.username ?? loading() }}' })
class ProbeComponent {
  protected readonly service = TestBed.inject(CurrentUserService);
  protected readonly user = this.service.user;
  protected readonly loading = this.service.loading;
}

describe('CurrentUserService', () => {
  let service: CurrentUserService;
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [ProbeComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CurrentUserService);
    httpMock = TestBed.inject(HttpTestingController);
    // El httpResource del servicio materializa su petición cuando el ciclo de
    // detección lee sus señales (igual que los componentes que leen `httpResource`);
    // un probe con binding de plantilla lo dispara y se drena el microtask.
    TestBed.createComponent(ProbeComponent).detectChanges();
    await Promise.resolve();
  });

  afterEach(() => httpMock.verify());

  /**
   * Deja que el recurso entregue la respuesta ya resuelta de forma asíncrona: la
   * entrega viaja en un microtask, no es síncrona.
   */
  const settle = async () => {
    await Promise.resolve();
  };

  it('deriva isAdmin solo cuando el rol admin está presente', async () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush({ username: 'ana', roles: ['admin', 'user'] });
    await settle();
    expect(service.isAdmin()).toBeTruthy();
    expect(service.username()).toBe('ana');
    expect(service.ready()).toBe(true);
    expect(service.loading()).toBe(false);
  });

  it('isAdmin es falso para un usuario común', async () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush({ username: 'luis', roles: ['user'] });
    await settle();
    expect(service.isAdmin()).toBeFalsy();
    expect(service.roles()).toEqual(['user']);
  });

  it('sin sesión (401) queda sin usuario y sin rol admin', async () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();
    expect(service.user()).toBeUndefined();
    expect(service.isAdmin()).toBeFalsy();
  });
});
