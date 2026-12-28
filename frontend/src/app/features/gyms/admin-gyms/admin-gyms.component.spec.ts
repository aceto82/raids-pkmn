import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { of } from 'rxjs';

import type { Gym, GymPageResponse } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { AdminGymsComponent } from './admin-gyms.component';

describe('AdminGymsComponent', () => {
  let httpMock: HttpTestingController;

  const gym: Gym = {
    id: '1',
    name: 'Parque',
    address: 'Calle 1',
    city: 'Bucaramanga',
    coordinates: { latitude: 7.1, longitude: -73.1 },
    status: 'PENDIENTE',
    createdBy: 'ana',
  };

  const pageResponse: GymPageResponse = {
    content: [gym],
    totalPages: 3,
    totalElements: 17,
    pageNumber: 0,
    pageSize: 8,
  };

  /**
   * Peticiones del listado admin capturadas (se retiran de las pendientes al
   * extraerlas). Se filtra por el sufijo `/admin` con `page` en los params: el
   * `url` de un `TestRequest` no incluye la query string, y así se distinguen de
   * las de `/admin/cities`.
   */
  const listRequests = () =>
    httpMock.match(
      (request) => request.url.endsWith('/api/v1/gyms/admin') && request.params.has('page'),
    );

  /** Resuelve la petición de ciudades admin pendiente, si la hay (las canceladas no). */
  const flushCities = () => {
    httpMock
      .match((request) => request.url.endsWith('/api/v1/gyms/admin/cities'))
      .filter((request) => !request.cancelled)
      .forEach((request) => request.flush(['Bucaramanga', 'Springfield']));
  };

  /**
   * Refresca el ciclo de cambios y drena los microtasks: el recurso materializa su
   * petición y entrega la respuesta ya resuelta de forma asíncrona.
   */
  const settle = async (fixture: { detectChanges: () => void }) => {
    flushCities();
    fixture.detectChanges();
    await Promise.resolve();
    fixture.detectChanges();
  };

  /** Espera a que expire el debounce de búsqueda (300 ms). */
  const afterDebounce = () => new Promise((resolve) => setTimeout(resolve, 350));

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AdminGymsComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        provideNoopAnimations(),
        { provide: MatSnackBar, useValue: { open: vi.fn() } },
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    flushCities();
    // Las peticiones canceladas al destruir el componente no se pueden resolver.
    httpMock.verify({ ignoreCancelled: true });
  });

  /**
   * Crea el componente y resuelve la primera página del listado. El `httpResource`
   * materializa su petición cuando el template lee sus señales, así que hace falta
   * el primer `detectChanges()` antes de capturar la petición.
   */
  async function createWithFirstPage(
    response: GymPageResponse = pageResponse,
  ): Promise<ComponentFixture<AdminGymsComponent>> {
    const fixture = TestBed.createComponent(AdminGymsComponent);
    fixture.detectChanges();
    listRequests()[0].flush(response);
    await settle(fixture);
    return fixture;
  }

  /** Rellena el buscador y deja correr el debounce hasta que se aplica el filtro. */
  async function typeSearch(
    fixture: ComponentFixture<AdminGymsComponent>,
    term: string,
  ): Promise<void> {
    const input = fixture.nativeElement.querySelector('#admin-gym-search') as HTMLInputElement;
    input.value = term;
    input.dispatchEvent(new Event('input'));
    await afterDebounce();
    await settle(fixture);
  }

  it('pide la primera página del listado paginado y las ciudades del filtro', async () => {
    const fixture = TestBed.createComponent(AdminGymsComponent);
    fixture.detectChanges();

    const list = listRequests()[0];
    expect(list.request.url).toContain('/api/v1/gyms/admin');
    expect(list.request.params.get('page')).toBe('0');
    expect(list.request.params.get('size')).toBe('8');
    expect(list.request.params.has('status')).toBeFalsy();
    expect(list.request.params.has('city')).toBeFalsy();
    expect(list.request.params.has('search')).toBeFalsy();
    expect(
      httpMock.match((request) => request.url.endsWith('/api/v1/gyms/admin/cities')),
    ).toHaveLength(1);

    list.flush(pageResponse);
    await settle(fixture);

    expect(fixture.componentInstance.gyms()).toHaveLength(1);
    expect(fixture.componentInstance.totalPages()).toBe(3);
    expect(fixture.nativeElement.textContent).toContain('Parque');
    expect(fixture.nativeElement.textContent).toContain('PENDIENTE');
  });

  it('el paginador navega a otra página conservando los filtros', async () => {
    const fixture = await createWithFirstPage();

    expect(fixture.nativeElement.querySelector('app-pager')).not.toBeNull();

    fixture.componentInstance.gotoPage(1);
    expect(fixture.componentInstance.page()).toBe(1);
    // El `httpResource` materializa la nueva petición al refrescar el ciclo de
    // cambios; solo después se puede capturar para resolverla.
    fixture.detectChanges();
    const request = listRequests().at(-1);
    expect(request?.request.params.get('page')).toBe('1');
    expect(request?.request.params.get('size')).toBe('8');
    request?.flush({ ...pageResponse, pageNumber: 1 });
    await settle(fixture);
    expect(fixture.componentInstance.gyms()).toHaveLength(1);
  });

  it('filtra por estado y reinicia la paginación a la página 0', async () => {
    const fixture = await createWithFirstPage({ ...pageResponse, pageNumber: 2 });
    fixture.componentInstance.gotoPage(2);
    await settle(fixture);
    listRequests()
      .at(-1)
      ?.flush({ ...pageResponse, pageNumber: 2 });
    await settle(fixture);

    fixture.componentInstance.onStatusChange('PENDIENTE');
    await settle(fixture);

    const request = listRequests().at(-1);
    expect(request?.request.params.get('status')).toBe('PENDIENTE');
    expect(request?.request.params.get('page')).toBe('0');
    expect(fixture.componentInstance.page()).toBe(0);
  });

  it('filtra por ciudad y reinicia la paginación a la página 0', async () => {
    const fixture = await createWithFirstPage();
    fixture.componentInstance.gotoPage(2);
    await settle(fixture);
    listRequests()
      .at(-1)
      ?.flush({ ...pageResponse, pageNumber: 2 });
    await settle(fixture);

    fixture.componentInstance.onCityChange('Bucaramanga');
    await settle(fixture);

    const request = listRequests().at(-1);
    expect(request?.request.params.get('city')).toBe('Bucaramanga');
    expect(request?.request.params.get('page')).toBe('0');
    expect(fixture.componentInstance.page()).toBe(0);
  });

  it('busca por nombre o dirección con debounce y reinicia la paginación', async () => {
    const fixture = await createWithFirstPage();
    fixture.componentInstance.gotoPage(2);
    await settle(fixture);
    listRequests()
      .at(-1)
      ?.flush({ ...pageResponse, pageNumber: 2 });
    await settle(fixture);

    await typeSearch(fixture, 'parque');

    const request = listRequests().at(-1);
    expect(request?.request.params.get('search')).toBe('parque');
    expect(request?.request.params.get('page')).toBe('0');
    expect(fixture.componentInstance.page()).toBe(0);
  });

  it('el estado vacío menciona el término buscado', async () => {
    const empty: GymPageResponse = {
      ...pageResponse,
      content: [],
      totalElements: 0,
      totalPages: 0,
    };
    const fixture = await createWithFirstPage(empty);

    await typeSearch(fixture, 'nada');
    listRequests().at(-1)?.flush(empty);
    await settle(fixture);

    expect(fixture.nativeElement.textContent).toContain(
      'No hay gimnasios que coincidan con «nada».',
    );
  });

  it('muestra el estado de error cuando la petición del listado falla', async () => {
    const fixture = TestBed.createComponent(AdminGymsComponent);
    fixture.detectChanges();
    listRequests()[0].flush(null, { status: 500, statusText: 'Server Error' });
    await settle(fixture);

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('No se pudo cargar la lista de gimnasios.');
    // No cae en el estado vacío: el fallo no se confunde con ausencia de datos.
    expect(text).not.toContain('No hay gimnasios');
  });

  it('informa del error de ciudades sin dejar el selector vacío sin aviso', async () => {
    const fixture = TestBed.createComponent(AdminGymsComponent);
    fixture.detectChanges();
    listRequests()[0].flush(pageResponse);
    httpMock
      .match((request) => request.url.endsWith('/api/v1/gyms/admin/cities'))
      .filter((request) => !request.cancelled)
      .forEach((request) => request.flush(null, { status: 500, statusText: 'Server Error' }));
    await settle(fixture);

    expect(fixture.nativeElement.textContent).toContain(
      'No se pudieron cargar las ciudades del filtro.',
    );
    expect(fixture.componentInstance.cities()).toEqual([]);
  });

  it('aprueba un gimnasio cambiando su estado a ACTIVO y recarga con los filtros activos', async () => {
    const fixture = await createWithFirstPage();
    const gymsService = TestBed.inject(GymsService);

    vi.spyOn(gymsService, 'changeStatus').mockReturnValue(of({ ...gym, status: 'ACTIVO' }));
    await fixture.componentInstance.changeStatus(gym, 'ACTIVO');
    await settle(fixture);

    expect(gymsService.changeStatus).toHaveBeenCalledWith('1', 'ACTIVO');
    // El reload conserva la consulta activa: misma página y mismos filtros.
    const reload = listRequests().at(-1);
    expect(reload?.request.params.get('page')).toBe('0');
    expect(reload?.request.params.get('size')).toBe('8');
  });
});
