import { Mock } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { BehaviorSubject } from 'rxjs';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { of, throwError } from 'rxjs';
import { MockedObject } from 'vitest';

import { GeolocationService } from '@core/geolocation/geolocation.service';
import { GeocodingService } from '@core/geolocation/geocoding.service';
import { GymsService } from '@features/gyms/gyms.service';
import { GymFormComponent } from './gym-form.component';

describe('GymFormComponent', () => {
  let fixture: ComponentFixture<GymFormComponent>;
  let gymsService: GymsService;
  let snackBar: MockedObject<MatSnackBar>;
  /**
   * Query params del route como subject: permite emitir `?edit=<id>` dentro del
   * test de precarga sin reconfigurar el TestBed (el componente lo lee con
   * `toSignal`, así que una emisión posterior re-dispara el `httpResource`).
   */
  let queryParams: BehaviorSubject<Map<string, string>>;

  beforeEach(() => {
    snackBar = {
      open: vi.fn(),
    } as unknown as MockedObject<MatSnackBar>;
    queryParams = new BehaviorSubject(new Map());
    TestBed.configureTestingModule({
      imports: [GymFormComponent, HttpClientTestingModule],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: MatSnackBar, useValue: snackBar },
        { provide: ActivatedRoute, useValue: { queryParamMap: queryParams.asObservable() } },
        {
          provide: GeocodingService,
          useValue: {
            reverseGeocode: vi
              .fn()
              .mockResolvedValue({ address: 'Calle 10 45, Centro', city: 'Bucaramanga' }),
          },
        },
        {
          provide: GeolocationService,
          useValue: {
            getCurrentPosition: vi.fn().mockResolvedValue({
              latitude: 7.06,
              longitude: -73.85,
            }),
          },
        },
      ],
    });
    fixture = TestBed.createComponent(GymFormComponent);
    gymsService = TestBed.inject(GymsService);
    vi.spyOn(gymsService, 'createGym').mockReturnValue(
      of({ id: '1' } as unknown as import('@features/gyms/models/gym').Gym),
    );
    vi.spyOn(gymsService, 'updateGym').mockReturnValue(
      of({ id: '1' } as unknown as import('@features/gyms/models/gym').Gym),
    );
    vi.spyOn(TestBed.inject(Router), 'navigate').mockReturnValue(Promise.resolve(true));
    fixture.detectChanges();
  });

  function fillValidForm() {
    fixture.componentInstance.form.patchValue({
      name: 'Parque Central',
      address: 'Calle 1 # 2-3',
      city: 'Bucaramanga',
      latitude: 7.1193,
      longitude: -73.1198,
    });
  }

  it('no envía cuando el formulario está incompleto', async () => {
    await fixture.componentInstance.onSubmit();
    expect(gymsService.createGym).not.toHaveBeenCalled();
  });

  it('rechaza una latitud fuera de rango sin enviar', async () => {
    fillValidForm();
    fixture.componentInstance.form.patchValue({ latitude: 120 });
    await fixture.componentInstance.onSubmit();
    expect(gymsService.createGym).not.toHaveBeenCalled();
  });

  it('crea el gimnasio con un envío válido', async () => {
    fillValidForm();
    await fixture.componentInstance.onSubmit();
    expect(gymsService.createGym).toHaveBeenCalledWith({
      name: 'Parque Central',
      address: 'Calle 1 # 2-3',
      city: 'Bucaramanga',
      latitude: 7.1193,
      longitude: -73.1198,
    });
    expect(snackBar.open).toHaveBeenCalledWith(
      expect.stringContaining('pendiente de aprobación'),
      'Cerrar',
      expect.anything(),
    );
  });

  it('onCoordinateChange actualiza latitud y longitud del formulario', () => {
    fixture.componentInstance.onCoordinateChange({ latitude: 7.5, longitude: -73.5 });
    expect(fixture.componentInstance.form.getRawValue().latitude).toBe(7.5);
    expect(fixture.componentInstance.form.getRawValue().longitude).toBe(-73.5);
    expect(fixture.componentInstance.formCoordinate()).toEqual({
      latitude: 7.5,
      longitude: -73.5,
    });
  });

  it('rellena dirección y ciudad al fijar la coordenada en el mapa', async () => {
    vi.useFakeTimers();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    vi.advanceTimersByTime(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('Calle 10 45, Centro');
    expect(fixture.componentInstance.form.getRawValue().city).toBe('Bucaramanga');
    vi.useRealTimers();
  });

  it('no sobrescribe una dirección editada manualmente', async () => {
    vi.useFakeTimers();
    fixture.componentInstance.form.patchValue({ address: 'Mi dirección' });
    fixture.componentInstance.form.controls.address.markAsDirty();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    vi.advanceTimersByTime(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('Mi dirección');
    vi.useRealTimers();
  });

  it('no geocodifica si el componente se destruye antes de que venza el debounce', async () => {
    vi.useFakeTimers();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    fixture.destroy();
    vi.advanceTimersByTime(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('');
    vi.useRealTimers();
  });

  it('no aplica el resultado si el componente se destruye durante la geocodificación', async () => {
    vi.useFakeTimers();
    let resolveGeocode!: (value: { address: string; city: string }) => void;
    const pending = new Promise<{ address: string; city: string }>((resolve) => {
      resolveGeocode = resolve;
    });
    (TestBed.inject(GeocodingService).reverseGeocode as Mock).mockReturnValue(pending);
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    vi.advanceTimersByTime(900);
    fixture.destroy();
    resolveGeocode({ address: 'Calle 10 45, Centro', city: 'Bucaramanga' });
    await pending;
    expect(fixture.componentInstance.form.getRawValue().address).toBe('');
    expect(fixture.componentInstance.form.getRawValue().city).toBe('');
    vi.useRealTimers();
  });

  it('aborta la geocodificación en vuelo al destruirse', async () => {
    vi.useFakeTimers();
    const signals: AbortSignal[] = [];
    (TestBed.inject(GeocodingService).reverseGeocode as Mock).mockImplementation(
      (_latitude: number, _longitude: number, signal?: AbortSignal) => {
        if (signal) signals.push(signal);
        return new Promise<never>(() => undefined);
      },
    );
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    vi.advanceTimersByTime(900);
    expect(signals.length).toBe(1);
    expect(signals[0].aborted).toBe(false);
    fixture.destroy();
    expect(signals[0].aborted).toBe(true);
    vi.useRealTimers();
  });

  it('aborta la geocodificación anterior al fijar una coordenada nueva', async () => {
    vi.useFakeTimers();
    const signals: AbortSignal[] = [];
    (TestBed.inject(GeocodingService).reverseGeocode as Mock).mockImplementation(
      (_latitude: number, _longitude: number, signal?: AbortSignal) => {
        if (signal) signals.push(signal);
        return new Promise<never>(() => undefined);
      },
    );
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1, longitude: -73.1 });
    vi.advanceTimersByTime(900);
    expect(signals.length).toBe(1);
    fixture.componentInstance.onCoordinateChange({ latitude: 7.2, longitude: -73.2 });
    expect(signals[0].aborted).toBe(true);
    vi.advanceTimersByTime(900);
    expect(signals.length).toBe(2);
    expect(signals[1].aborted).toBe(false);
    vi.useRealTimers();
  });

  it('no actualiza el formulario si se destruye durante useMyLocation', async () => {
    let resolvePosition!: (value: { latitude: number; longitude: number }) => void;
    const pending = new Promise<{ latitude: number; longitude: number }>((resolve) => {
      resolvePosition = resolve;
    });
    (TestBed.inject(GeolocationService).getCurrentPosition as Mock).mockReturnValue(pending);
    const locating = fixture.componentInstance.useMyLocation();
    fixture.destroy();
    resolvePosition({ latitude: 7.06, longitude: -73.85 });
    await locating;
    expect(fixture.componentInstance.form.getRawValue().latitude).toBeNull();
    expect(fixture.componentInstance.form.getRawValue().longitude).toBeNull();
  });

  it('no muestra el aviso si se destruye durante useMyLocation con error', async () => {
    let rejectPosition!: (reason: unknown) => void;
    const pending = new Promise<{ latitude: number; longitude: number }>((_resolve, reject) => {
      rejectPosition = reject;
    });
    (TestBed.inject(GeolocationService).getCurrentPosition as Mock).mockReturnValue(pending);
    const locating = fixture.componentInstance.useMyLocation();
    fixture.destroy();
    rejectPosition(new Error('permiso denegado'));
    await locating;
    expect(snackBar.open).not.toHaveBeenCalled();
  });

  it('no dispara una segunda petición de ubicación mientras hay una en vuelo', async () => {
    let resolvePosition!: (value: { latitude: number; longitude: number }) => void;
    const pending = new Promise<{ latitude: number; longitude: number }>((resolve) => {
      resolvePosition = resolve;
    });
    const geolocation = TestBed.inject(GeolocationService);
    (geolocation.getCurrentPosition as Mock).mockReturnValue(pending);

    const first = fixture.componentInstance.useMyLocation();
    const second = fixture.componentInstance.useMyLocation(); // en vuelo: no debe repetir

    expect(geolocation.getCurrentPosition).toHaveBeenCalledTimes(1);
    expect(fixture.componentInstance.locating()).toBe(true);

    resolvePosition({ latitude: 7.06, longitude: -73.85 });
    await Promise.all([first, second]);
    expect(fixture.componentInstance.form.getRawValue().latitude).toBe(7.06);
    expect(fixture.componentInstance.locating()).toBe(false);
  });

  it('en modo edición precarga el gimnasio cargándolo por id vía de administración', async () => {
    const gym = {
      id: 'gym-1',
      name: 'Gimnasio Norte',
      address: 'Av. Siempreviva 742',
      city: 'Springfield',
      coordinates: { latitude: 7.1, longitude: -73.1 },
      status: 'PENDIENTE',
    } as const;

    // El parámetro `edit` llega después de la creación: el componente reacciona
    // con `toSignal` y dispara el GET /api/v1/gyms/admin/gym-1.
    queryParams.next(new Map([['edit', 'gym-1']]));
    fixture.detectChanges();

    const httpMock = TestBed.inject(HttpTestingController);
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/gyms/admin/gym-1'));
    expect(request.request.method).toBe('GET');
    request.flush(gym);
    await Promise.resolve();
    fixture.detectChanges();

    // El `effect()` documentado que parchea el FormGroup corre en el scheduler
    // zoneless, que se drena en una macrotask: un `setTimeout(0)` y un ciclo de
    // cambios bastan para el aserto.
    await new Promise((resolve) => setTimeout(resolve, 0));
    fixture.detectChanges();

    expect(fixture.componentInstance.editingGym()).toEqual(gym);
    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      name: 'Gimnasio Norte',
      address: 'Av. Siempreviva 742',
      city: 'Springfield',
      latitude: 7.1,
      longitude: -73.1,
    });
    httpMock.verify();
  });

  it('muestra el mensaje del backend cuando se supera la cuota diaria', async () => {
    (gymsService.createGym as Mock).mockReturnValue(
      throwError(() => ({ error: { detail: 'Límite diario alcanzado' } })),
    );
    fillValidForm();
    await fixture.componentInstance.onSubmit();
    expect(snackBar.open).toHaveBeenCalledWith(
      'Límite diario alcanzado',
      'Cerrar',
      expect.anything(),
    );
    expect(fixture.componentInstance.form.value.name).toBe('Parque Central');
  });
});
