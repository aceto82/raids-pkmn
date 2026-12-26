import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';

import { environment } from '@env/environment';
import type { Gym } from '@features/gyms/models/gym';
import { MyGymsComponent } from './my-gyms.component';

const gyms: Gym[] = [
  {
    id: '1',
    name: 'Parque',
    address: 'Calle 1',
    city: 'Bucaramanga',
    coordinates: { latitude: 7.1, longitude: -73.1 },
    status: 'PENDIENTE',
    createdBy: 'ana',
  },
  {
    id: '2',
    name: 'Plaza',
    address: 'Calle 2',
    city: 'Bucaramanga',
    coordinates: { latitude: 7.2, longitude: -73.2 },
    status: 'ACTIVO',
  },
];

describe('MyGymsComponent', () => {
  let fixture: ComponentFixture<MyGymsComponent>;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [MyGymsComponent, HttpClientTestingModule],
      providers: [provideRouter([]), provideNoopAnimations()],
    });
    fixture = TestBed.createComponent(MyGymsComponent);
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => httpMock.verify());

  it('muestra cada gimnasio propio con su estado', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/mine`).flush(gyms);
    await Promise.resolve();
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Parque');
    expect(text).toContain('PENDIENTE');
    expect(text).toContain('Plaza');
    expect(text).toContain('ACTIVO');
  });

  it('muestra el estado de error cuando la petición falla', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/mine`).flush(null, {
      status: 500,
      statusText: 'Server Error',
    });
    await Promise.resolve();
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('No se pudo cargar la lista de tus gimnasios.');
    // No cae en el estado vacío: el fallo no se confunde con no haber creado nada.
    expect(text).not.toContain('Todavía no has creado');
  });

  it('muestra un estado vacío sin gimnasios', async () => {
    httpMock.expectOne(`${environment.backendUrl}/api/v1/gyms/mine`).flush([]);
    await Promise.resolve();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Todavía no has creado');
  });
});
