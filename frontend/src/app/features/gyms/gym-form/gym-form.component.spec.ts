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
