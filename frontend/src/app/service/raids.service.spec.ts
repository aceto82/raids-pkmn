import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../environments/environment';
import { Gym } from '../models/gym';
import { Raid, RaidCreateRequest } from '../models/raid';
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
    nivel: { id: 'nivel-5', descripcion: 'Nivel 5', icono: 'star', estado: 'A' },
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
    nivelId: 'nivel-5',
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

  it('listRaids consulta GET /api/v1/raids y devuelve la lista', () => {
    let result: Raid[] | undefined;
    service.listRaids().subscribe((raids) => (result = raids));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids`);
    expect(req.request.method).toBe('GET');
    req.flush([raid]);
    expect(result).toEqual([raid]);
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
    expect(result?.confirmedByMe).toBeTrue();
  });

  it('unconfirmAttendance hace DELETE a /api/v1/raids/{id}/confirm', () => {
    let result: Raid | undefined;
    service.unconfirmAttendance('raid-1').subscribe((updated) => (result = updated));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids/raid-1/confirm`);
    expect(req.request.method).toBe('DELETE');
    req.flush({ ...raid, confirmedCount: 2, confirmedByMe: false });
    expect(result?.confirmedCount).toBe(2);
    expect(result?.confirmedByMe).toBeFalse();
  });

  it('deleteRaid hace DELETE a /api/v1/raids/{id}', () => {
    let completed = false;
    service.deleteRaid('raid-1').subscribe(() => (completed = true));

    const req = httpMock.expectOne(`${environment.backendUrl}/api/v1/raids/raid-1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    expect(completed).toBeTrue();
  });
});
