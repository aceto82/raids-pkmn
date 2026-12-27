import { TestBed } from '@angular/core/testing';
import { HttpParams } from '@angular/common/http';

import { environment } from '@env/environment';
import { GymsService } from './gyms.service';

describe('GymsService', () => {
  let service: GymsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(GymsService);
  });

  it('listGymsRequest describe el GET /api/v1/gyms con paginación por defecto', () => {
    const descriptor = service.listGymsRequest();
    // El servicio siempre construye `HttpParams`; el cast acota la unión del descriptor.
    const params = descriptor.params as HttpParams;

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms`);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('8');
    expect(params.has('search')).toBeFalsy();
    expect(params.has('city')).toBeFalsy();
  });

  it('listGymsRequest incluye la búsqueda cuando se proporciona', () => {
    const descriptor = service.listGymsRequest(0, 8, 'pikachu');

    expect((descriptor.params as HttpParams).get('search')).toBe('pikachu');
  });

  it('listGymsRequest incluye la ciudad cuando se proporciona', () => {
    const descriptor = service.listGymsRequest(0, 8, undefined, 'Barrancabermeja');

    expect((descriptor.params as HttpParams).get('city')).toBe('Barrancabermeja');
  });

  it('listCitiesRequest describe el GET /api/v1/gyms/cities', () => {
    const descriptor = service.listCitiesRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/cities`);
    expect(descriptor.params).toBeUndefined();
  });

  it('listGymsRequest combina paginación, búsqueda y ciudad', () => {
    const descriptor = service.listGymsRequest(2, 20, 'norte', 'Springfield');
    const params = descriptor.params as HttpParams;

    expect(params.get('page')).toBe('2');
    expect(params.get('size')).toBe('20');
    expect(params.get('search')).toBe('norte');
    expect(params.get('city')).toBe('Springfield');
  });

  it('listGymsRequest incluye lat, lng y radiusKm cuando hay filtro de cercanía', () => {
    const descriptor = service.listGymsRequest(0, 8, undefined, undefined, {
      lat: 7.06,
      lng: -73.85,
      radiusKm: 40,
    });
    const params = descriptor.params as HttpParams;

    expect(params.get('lat')).toBe('7.06');
    expect(params.get('lng')).toBe('-73.85');
    expect(params.get('radiusKm')).toBe('40');
  });

  it('listGymsRequest omite la ciudad cuando el filtro de cercanía está activo', () => {
    const descriptor = service.listGymsRequest(0, 8, undefined, 'Barrancabermeja', {
      lat: 7.06,
      lng: -73.85,
      radiusKm: 10,
    });
    const params = descriptor.params as HttpParams;

    expect(params.has('city')).toBeFalsy();
    expect(params.get('radiusKm')).toBe('10');
  });

  it('listGymsRequest combina búsqueda, paginación y filtro de cercanía', () => {
    const descriptor = service.listGymsRequest(1, 4, 'centro', undefined, {
      lat: 7.06,
      lng: -73.85,
      radiusKm: 25,
    });
    const params = descriptor.params as HttpParams;

    expect(params.get('page')).toBe('1');
    expect(params.get('size')).toBe('4');
    expect(params.get('search')).toBe('centro');
    expect(params.get('lat')).toBe('7.06');
    expect(params.get('radiusKm')).toBe('25');
  });

  it('myGymsRequest describe el GET /api/v1/gyms/mine con paginación por defecto y ningún filtro', () => {
    const descriptor = service.myGymsRequest();
    const params = descriptor.params as HttpParams;

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/mine`);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('8');
    expect(params.has('search')).toBeFalsy();
    expect(params.has('city')).toBeFalsy();
  });

  it('myGymsRequest incluye búsqueda y ciudad cuando se proporcionan', () => {
    const descriptor = service.myGymsRequest(2, 20, {
      city: 'Bucaramanga',
      search: 'norte',
    });
    const params = descriptor.params as HttpParams;

    expect(params.get('page')).toBe('2');
    expect(params.get('size')).toBe('20');
    expect(params.get('city')).toBe('Bucaramanga');
    expect(params.get('search')).toBe('norte');
  });

  it('myCitiesRequest describe el GET /api/v1/gyms/mine/cities', () => {
    const descriptor = service.myCitiesRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/mine/cities`);
    expect(descriptor.params).toBeUndefined();
  });

  it('adminGymsRequest incluye paginación por defecto y ningún filtro sin argumentos', () => {
    const descriptor = service.adminGymsRequest();
    const params = descriptor.params as HttpParams;

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/admin`);
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('8');
    expect(params.has('status')).toBeFalsy();
    expect(params.has('city')).toBeFalsy();
    expect(params.has('search')).toBeFalsy();
  });

  it('adminGymsRequest incluye el estado cuando se proporciona', () => {
    const descriptor = service.adminGymsRequest(0, 8, { status: 'PENDIENTE' });

    expect((descriptor.params as HttpParams).get('status')).toBe('PENDIENTE');
  });

  it('adminGymsRequest combina paginación, estado, ciudad y búsqueda', () => {
    const descriptor = service.adminGymsRequest(2, 20, {
      status: 'INACTIVO',
      city: 'Bucaramanga',
      search: 'norte',
    });
    const params = descriptor.params as HttpParams;

    expect(params.get('page')).toBe('2');
    expect(params.get('size')).toBe('20');
    expect(params.get('status')).toBe('INACTIVO');
    expect(params.get('city')).toBe('Bucaramanga');
    expect(params.get('search')).toBe('norte');
  });

  it('adminGymRequest describe el GET /api/v1/gyms/admin/{id}', () => {
    const descriptor = service.adminGymRequest('gym-1');

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/admin/gym-1`);
    expect(descriptor.params).toBeUndefined();
  });

  it('adminCitiesRequest describe el GET /api/v1/gyms/admin/cities', () => {
    const descriptor = service.adminCitiesRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/admin/cities`);
    expect(descriptor.params).toBeUndefined();
  });
});
