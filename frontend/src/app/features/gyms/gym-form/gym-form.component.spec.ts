import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { of, throwError } from 'rxjs';

import { GeolocationService } from '@core/geolocation/geolocation.service';
import { GeocodingService } from '@core/geolocation/geocoding.service';
import { GymsService } from '@features/gyms/gyms.service';
import { GymFormComponent } from './gym-form.component';

describe('GymFormComponent', () => {
  let fixture: ComponentFixture<GymFormComponent>;
  let gymsService: GymsService;
  let snackBar: jasmine.SpyObj<MatSnackBar>;

  beforeEach(() => {
    snackBar = jasmine.createSpyObj<MatSnackBar>('MatSnackBar', ['open']);
    TestBed.configureTestingModule({
      imports: [GymFormComponent, HttpClientTestingModule],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: MatSnackBar, useValue: snackBar },
        { provide: ActivatedRoute, useValue: { queryParamMap: of(new Map()) } },
        {
          provide: GeocodingService,
          useValue: {
            reverseGeocode: jasmine
              .createSpy('reverseGeocode')
              .and.resolveTo({ address: 'Calle 10 45, Centro', city: 'Bucaramanga' }),
          },
        },
        {
          provide: GeolocationService,
          useValue: {
            getCurrentPosition: jasmine.createSpy('getCurrentPosition').and.resolveTo({
              latitude: 7.06,
              longitude: -73.85,
            }),
          },
        },
      ],
    });
    fixture = TestBed.createComponent(GymFormComponent);
    gymsService = TestBed.inject(GymsService);
    spyOn(gymsService, 'createGym').and.returnValue(
      of({ id: '1' } as unknown as import('@features/gyms/models/gym').Gym),
    );
    spyOn(gymsService, 'updateGym').and.returnValue(
      of({ id: '1' } as unknown as import('@features/gyms/models/gym').Gym),
    );
    spyOn(TestBed.inject(Router), 'navigate').and.returnValue(Promise.resolve(true));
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
      jasmine.stringContaining('pendiente de aprobación'),
      'Cerrar',
      jasmine.anything(),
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
    jasmine.clock().install();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    jasmine.clock().tick(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('Calle 10 45, Centro');
    expect(fixture.componentInstance.form.getRawValue().city).toBe('Bucaramanga');
    jasmine.clock().uninstall();
  });

  it('no sobrescribe una dirección editada manualmente', async () => {
    jasmine.clock().install();
    fixture.componentInstance.form.patchValue({ address: 'Mi dirección' });
    fixture.componentInstance.form.controls.address.markAsDirty();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    jasmine.clock().tick(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('Mi dirección');
    jasmine.clock().uninstall();
  });

  it('no geocodifica si el componente se destruye antes de que venza el debounce', async () => {
    jasmine.clock().install();
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    fixture.destroy();
    jasmine.clock().tick(900);
    await Promise.resolve();
    expect(fixture.componentInstance.form.getRawValue().address).toBe('');
    jasmine.clock().uninstall();
  });

  it('no aplica el resultado si el componente se destruye durante la geocodificación', async () => {
    jasmine.clock().install();
    let resolveGeocode!: (value: { address: string; city: string }) => void;
    const pending = new Promise<{ address: string; city: string }>((resolve) => {
      resolveGeocode = resolve;
    });
    (TestBed.inject(GeocodingService).reverseGeocode as jasmine.Spy).and.returnValue(pending);
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    jasmine.clock().tick(900);
    fixture.destroy();
    resolveGeocode({ address: 'Calle 10 45, Centro', city: 'Bucaramanga' });
    await pending;
    expect(fixture.componentInstance.form.getRawValue().address).toBe('');
    expect(fixture.componentInstance.form.getRawValue().city).toBe('');
    jasmine.clock().uninstall();
  });

  it('aborta la geocodificación en vuelo al destruirse', async () => {
    jasmine.clock().install();
    const signals: AbortSignal[] = [];
    (TestBed.inject(GeocodingService).reverseGeocode as jasmine.Spy).and.callFake(
      (_latitude: number, _longitude: number, signal?: AbortSignal) => {
        if (signal) signals.push(signal);
        return new Promise<never>(() => undefined);
      },
    );
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1193, longitude: -73.1198 });
    jasmine.clock().tick(900);
    expect(signals.length).toBe(1);
    expect(signals[0].aborted).toBe(false);
    fixture.destroy();
    expect(signals[0].aborted).toBe(true);
    jasmine.clock().uninstall();
  });

  it('aborta la geocodificación anterior al fijar una coordenada nueva', async () => {
    jasmine.clock().install();
    const signals: AbortSignal[] = [];
    (TestBed.inject(GeocodingService).reverseGeocode as jasmine.Spy).and.callFake(
      (_latitude: number, _longitude: number, signal?: AbortSignal) => {
        if (signal) signals.push(signal);
        return new Promise<never>(() => undefined);
      },
    );
    fixture.componentInstance.onCoordinateChange({ latitude: 7.1, longitude: -73.1 });
    jasmine.clock().tick(900);
    expect(signals.length).toBe(1);
    fixture.componentInstance.onCoordinateChange({ latitude: 7.2, longitude: -73.2 });
    expect(signals[0].aborted).toBe(true);
    jasmine.clock().tick(900);
    expect(signals.length).toBe(2);
    expect(signals[1].aborted).toBe(false);
    jasmine.clock().uninstall();
  });

  it('no actualiza el formulario si se destruye durante useMyLocation', async () => {
    let resolvePosition!: (value: { latitude: number; longitude: number }) => void;
    const pending = new Promise<{ latitude: number; longitude: number }>((resolve) => {
      resolvePosition = resolve;
    });
    (TestBed.inject(GeolocationService).getCurrentPosition as jasmine.Spy).and.returnValue(pending);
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
    (TestBed.inject(GeolocationService).getCurrentPosition as jasmine.Spy).and.returnValue(pending);
    const locating = fixture.componentInstance.useMyLocation();
    fixture.destroy();
    rejectPosition(new Error('permiso denegado'));
    await locating;
    expect(snackBar.open).not.toHaveBeenCalled();
  });

  it('muestra el mensaje del backend cuando se supera la cuota diaria', async () => {
    (gymsService.createGym as jasmine.Spy).and.returnValue(
      throwError(() => ({ error: { detail: 'Límite diario alcanzado' } })),
    );
    fillValidForm();
    await fixture.componentInstance.onSubmit();
    expect(snackBar.open).toHaveBeenCalledWith(
      'Límite diario alcanzado',
      'Cerrar',
      jasmine.anything(),
    );
    expect(fixture.componentInstance.form.value.name).toBe('Parque Central');
  });
});
