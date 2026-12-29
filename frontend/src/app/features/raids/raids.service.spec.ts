import { TestBed } from '@angular/core/testing';
import { HttpParams, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '@env/environment';
import type { Gym } from '@features/gyms/models/gym';
import type { Raid, RaidCreateRequest } from '@features/raids/models/raid';
import { RaidsService } from './raids.service';

describe('RaidsService', () => {
  let service: RaidsService;
  let httpMock: HttpTestingController;

  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
    status: 'ACTIVO',
  };

  const raid: Raid = {
    id: 'raid-1',
    gym,
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic', 'fighting'],
    bossShiny: false,
    bossDark: true,
    sprites: { front_default: 'https://sprite/front.png', front_shiny: 'https://sprite/shiny.png' },
    level: { id: 'nivel-5', description: 'Nivel 5', icon: 'star', status: 'A' },
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: '2026-06-27T15:30:00-05:00',
    confirmedCount: 3,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  const request: RaidCreateRequest = {
    gymId: 'gym-1',
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic', 'fighting'],
    bossShiny: false,
    bossDark: true,
    levelId: 'nivel-5',
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    initialConfirmed: 2,
    raidTime: '2026-06-27T15:30:00-05:00',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(RaidsService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('listRaidsRequest describe el GET /api/v1/raids paginado', () => {
    const descriptor = service.listRaidsRequest(0, 8);

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/raids`);
    expect(descriptor.method).toBeUndefined();
    const params = descriptor.params as HttpParams;
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('8');
  });

  it('listRaidsRequest incluye la ciudad cuando se proporciona', () => {
    const descriptor = service.listRaidsRequest(0, 8, 'Barrancabermeja');

    expect((descriptor.params as HttpParams).get('city')).toBe('Barrancabermeja');
  });

  it('listRaidsRequest incluye lat, lng y radiusKm cuando hay filtro de cercanía', () => {
    const descriptor = service.listRaidsRequest(0, 8, undefined, {
      lat: 7.06,
      lng: -73.85,
      radiusKm: 40,
    });
    const params = descriptor.params as HttpParams;

    expect(params.get('lat')).toBe('7.06');
    expect(params.get('lng')).toBe('-73.85');
    expect(params.get('radiusKm')).toBe('40');
  });

  it('listRaidsRequest omite la ciudad cuando el filtro de cercanía está activo', () => {
    const descriptor = service.listRaidsRequest(2, 8, 'Barrancabermeja', {
      lat: 7.06,
      lng: -73.85,
      radiusKm: 25,
    });
    const params = descriptor.params as HttpParams;

    expect(params.has('city')).toBeFalsy();
    expect(params.get('page')).toBe('2');
    expect(params.get('radiusKm')).toBe('25');
  });

  // --- Detalle público y URL compartible (change add-public-raid-share-view) ---

  it('getRaidRequest describe el GET /api/v1/raids/{id} sin parámetros', () => {
    const descriptor = service.getRaidRequest('raid-1');

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/raids/raid-1`);
  });

  it('shareUrl apunta a la página de compartir del backend', () => {
    expect(service.shareUrl('raid-1')).toBe(`${environment.backendUrl}/r/raid-1`);
  });

  it('listCitiesRequest describe el GET /api/v1/gyms/cities', () => {
    const descriptor = service.listCitiesRequest();

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/gyms/cities`);
  });

  it('createRaid envía el cuerpo a POST /api/v1/raids', () => {
    let result: Raid | undefined;
    service.createRaid(request).subscribe((created) => (result = created));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush(raid);
    expect(result).toEqual(raid);
  });

  it('createRaid propaga el error 400 de horario inválido', () => {
    let error: { status?: number } | undefined;
    service.createRaid(request).subscribe({ error: (e) => (error = e) });

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids`);
    req.flush(
      {
        status: 400,
        message: 'La hora de la raid no puede ser anterior a la hora actual del servidor',
      },
      {
        status: 400,
        statusText: 'Bad Request',
      },
    );
    expect(error?.status).toBe(400);
  });

  it('confirmAttendance hace POST a /api/v1/raids/{id}/confirm', () => {
    let result: Raid | undefined;
    service.confirmAttendance('raid-1').subscribe((updated) => (result = updated));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids/raid-1/confirm`);
    expect(req.request.method).toBe('POST');
    req.flush({ ...raid, confirmedCount: 4, confirmedByMe: true });
    expect(result?.confirmedCount).toBe(4);
    expect(result?.confirmedByMe).toBeTruthy();
  });

  it('unconfirmAttendance hace DELETE a /api/v1/raids/{id}/confirm', () => {
    let result: Raid | undefined;
    service.unconfirmAttendance('raid-1').subscribe((updated) => (result = updated));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids/raid-1/confirm`);
    expect(req.request.method).toBe('DELETE');
    req.flush({ ...raid, confirmedCount: 2, confirmedByMe: false });
    expect(result?.confirmedCount).toBe(2);
    expect(result?.confirmedByMe).toBeFalsy();
  });

  it('deleteRaid hace DELETE a /api/v1/raids/{id}', () => {
    let completed = false;
    service.deleteRaid('raid-1').subscribe(() => (completed = true));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids/raid-1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(completed).toBeTruthy();
  });
});
