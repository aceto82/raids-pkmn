import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';

import { environment } from '@env/environment';
import { CurrentUserService } from './current-user.service';

describe('CurrentUserService', () => {
  let service: CurrentUserService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(CurrentUserService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('deriva isAdmin solo cuando el rol admin está presente', () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush({ username: 'ana', roles: ['admin', 'user'] });
    expect(service.isAdmin()).toBeTruthy();
    expect(service.username()).toBe('ana');
  });

  it('isAdmin es falso para un usuario común', () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush({ username: 'luis', roles: ['user'] });
    expect(service.isAdmin()).toBeFalsy();
    expect(service.roles()).toEqual(['user']);
  });

  it('sin sesión (401) queda sin usuario y sin rol admin', () => {
    httpMock
      .expectOne(`${environment.backendUrl}/api/v1/me`)
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(service.user()).toBeUndefined();
    expect(service.isAdmin()).toBeFalsy();
  });
});
