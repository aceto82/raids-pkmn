import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { of } from 'rxjs';

import { environment } from '@env/environment';
import type { Gym } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { AdminGymsComponent } from './admin-gyms.component';

const gym: Gym = {
  id: '1',
  name: 'Parque',
  address: 'Calle 1',
  city: 'Bucaramanga',
  coordinates: { latitude: 7.1, longitude: -73.1 },
  status: 'PENDIENTE',
  createdBy: 'ana',
};

describe('AdminGymsComponent', () => {
  let fixture: ComponentFixture<AdminGymsComponent>;
  let httpMock: HttpTestingController;
  let gymsService: GymsService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminGymsComponent, HttpClientTestingModule],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
      ],
    });
    fixture = TestBed.createComponent(AdminGymsComponent);
    httpMock = TestBed.inject(HttpTestingController);
    gymsService = TestBed.inject(GymsService);
    fixture.detectChanges();
  });

  afterEach(() => httpMock.verify());

  it('lista los gimnasios pendientes con el filtro aplicado', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/admin`).flush([]);
    fixture.componentInstance.statusFilter.set('PENDIENTE');
    fixture.detectChanges();
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/admin?status=PENDIENTE`).flush([gym]);
    await Promise.resolve();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Parque');
    expect(fixture.nativeElement.textContent).toContain('PENDIENTE');
  });

  it('muestra el estado de error cuando la petición falla', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/admin`).flush(null, {
      status: 500,
      statusText: 'Server Error',
    });
    await Promise.resolve();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('No se pudo cargar la lista de gimnasios.');
    // No cae en el estado vacío: el fallo no se confunde con ausencia de datos.
    expect(text).not.toContain('No hay gimnasios con este estado.');
  });

  it('aprueba un gimnasio cambiando su estado a ACTIVO', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/admin`).flush([]);
    spyOn(gymsService, 'changeStatus').and.returnValue(of({ ...gym, status: 'ACTIVO' }));
    const pending = fixture.componentInstance.changeStatus(gym, 'ACTIVO');
    await pending;
    fixture.detectChanges();
    await Promise.resolve();
    fixture.detectChanges();
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/admin`).flush([]);
    expect(gymsService.changeStatus).toHaveBeenCalledWith('1', 'ACTIVO');
  });
});
