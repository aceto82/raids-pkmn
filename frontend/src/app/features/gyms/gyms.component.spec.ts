import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Router } from '@angular/router';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { GymsComponent } from './gyms.component';
import { GymsListStore } from '@features/gyms/gyms-list.store';
import type { Gym, GymPageResponse } from '@features/gyms/models/gym';

describe('GymsComponent', () => {
  let httpMock: HttpTestingController;
  let store: InstanceType<typeof GymsListStore>;

  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Springfield',
    coordinates: { latitude: 1, longitude: 2 },
  };

  const pageResponse: GymPageResponse = {
    content: [gym],
    totalPages: 3,
    totalElements: 17,
    pageNumber: 0,
    pageSize: 8,
  };

  /** Peticiones del listado capturadas (se retiran de las pendientes al extraerlas). */
  const listRequests = () => httpMock.match((request) => request.url.endsWith('/api/v1/gyms'));

  /** Resuelve la petición de ciudades pendiente, si la hay (las canceladas al destruir no). */
  const flushCities = () => {
    httpMock
      .match((request) => request.url.endsWith('/api/v1/gyms/cities'))
      .filter((request) => !request.cancelled)
      .forEach((request) => request.flush(['Barrancabermeja', 'Bucaramanga']));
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

  /**
   * Espera a que expire el debounce de búsqueda (300 ms). Se usa el reloj real y no
   * el de Jasmine porque `debounceTime` de rxjs no lo respeta en este setup.
   */
  const afterDebounce = () => new Promise((resolve) => setTimeout(resolve, 350));

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GymsComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        provideNoopAnimations(),
      ],
    });
    store = TestBed.inject(GymsListStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    // Resuelve la petición de ciudades si el test no pasó por `settle`.
    flushCities();
    // Las peticiones canceladas al destruir el componente no se pueden resolver.
    httpMock.verify({ ignoreCancelled: true });
  });

  it('primera visita: carga la primera página desde el servidor', async () => {
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();

    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('8');
    expect(request.request.params.has('search')).toBeFalse();

    request.flush(pageResponse);
    await settle(fixture);

    expect(fixture.componentInstance.gyms()).toEqual([gym]);
    expect(fixture.componentInstance.totalPages()).toBe(3);
  });

  it('restauración: con cache no llama al servidor y pinta la lista guardada', async () => {
    store.setSearch('parque');
    store.setResults([gym], 2, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();

    // Request condicional: al restaurar la vista conservada no se dispara ningún fetch.
    expect(listRequests().length).toBe(0);
    expect(fixture.componentInstance.gyms()).toEqual([gym]);
    expect(fixture.componentInstance.page()).toBe(2);
    expect(fixture.componentInstance.search()).toBe('parque');
    expect(fixture.componentInstance.loading()).toBeFalse();
  });

  it('búsqueda: resetea la página a 0, consulta con debounce y actualiza el store', async () => {
    store.setResults([gym], 2, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    const input = fixture.nativeElement.querySelector('#gym-search') as HTMLInputElement;
    input.value = 'norte';
    input.dispatchEvent(new Event('input'));

    // La paginación se resetea al teclear; la petición espera al debounce.
    expect(store.page()).toBe(0);
    expect(listRequests().length).toBe(0);

    await afterDebounce();
    await settle(fixture);
    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('search')).toBe('norte');

    request.flush(pageResponse);
    await settle(fixture);

    expect(store.hasCache()).toBeTrue();
    expect(fixture.componentInstance.gyms()).toEqual([gym]);
  });

  it('cambio de página: actualiza el estado conservado con la respuesta fresca', async () => {
    store.setResults([gym], 0, 5);
    const otherGym: Gym = { ...gym, id: 'gym-2', name: 'Gimnasio Sur' };
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    fixture.componentInstance.gotoPage(1);
    await settle(fixture);

    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('1');
    request.flush({ ...pageResponse, content: [otherGym], pageNumber: 1 });
    await settle(fixture);

    expect(store.page()).toBe(1);
    expect(store.gyms()).toEqual([otherGym]);
  });

  it('error de fetch: no toca el estado conservado y muestra error', async () => {
    store.setResults([gym], 1, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    fixture.componentInstance.gotoPage(2);
    await settle(fixture);

    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('2');
    request.flush(null, { status: 500, statusText: 'Server Error' });
    await settle(fixture);

    expect(fixture.componentInstance.error()).toBeTrue();
    // El estado conservado no se toca: se mantiene la última vista válida.
    expect(store.gyms()).toEqual([gym]);
    expect(store.page()).toBe(2);
  });

  it('navegación durante una búsqueda debounced pendiente: no dispara la petición', async () => {
    // Con vista conservada el montaje no consulta el servidor: cualquier petición
    // adicional solo puede venir de la búsqueda debounced pendiente.
    store.setResults([gym], 0, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    const input = fixture.nativeElement.querySelector('#gym-search') as HTMLInputElement;
    input.value = 'norte';
    input.dispatchEvent(new Event('input'));

    // El usuario abandona la pantalla antes de que expire el debounce: la suscripción
    // muere con el componente y la búsqueda pendiente nunca se consulta.
    fixture.destroy();
    await afterDebounce();

    expect(listRequests().length).toBe(0);
  });

  it('respuesta en vuelo al abandonar el listado: se descarta y no actualiza el estado', async () => {
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    const [request] = listRequests();
    expect(request.cancelled).toBeFalse();

    fixture.destroy();

    // Al destruirse el componente se aborta la petición en vuelo: no hay respuesta que
    // pueda actualizar la lista ni los estados de carga o error.
    expect(request.cancelled).toBeTrue();
    expect(store.gyms()).toEqual([]);
    expect(store.hasCache()).toBeFalse();
  });

  it('restauración con scroll: desplaza suavemente a la posición guardada', async () => {
    const scrollToSpy = spyOn(window, 'scrollTo');
    store.setResults([gym], 0, 5);
    store.setScroll(480);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    flushCities();
    // afterNextRender se resuelve tras el render; whenStable drena las tareas pendientes.
    await fixture.whenStable();
    expect(scrollToSpy.calls.count()).toBe(1);
    expect(scrollToSpy.calls.mostRecent().args[0] as ScrollToOptions).toEqual({
      top: 480,
      behavior: 'smooth',
    });
  });

  it('atajo Ctrl+K: enfoca el campo de búsqueda; una "k" sin modificador no', async () => {
    store.setResults([gym], 0, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    flushCities();
    await fixture.whenStable();

    const input = fixture.nativeElement.querySelector('#gym-search') as HTMLInputElement;
    expect(document.activeElement).not.toBe(input);

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'k', ctrlKey: true }));
    fixture.detectChanges();
    expect(document.activeElement).toBe(input);

    input.blur();
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'k' }));
    fixture.detectChanges();
    expect(document.activeElement).not.toBe(input);
  });

  it('ciudad: carga el catálogo y al elegir una ciudad consulta con city y resetea la página', async () => {
    store.setResults([gym], 2, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    flushCities();
    await settle(fixture);

    expect(fixture.componentInstance.cities()).toEqual(['Barrancabermeja', 'Bucaramanga']);

    fixture.componentInstance.onCityChange('Barrancabermeja');
    await settle(fixture);

    expect(store.city()).toBe('Barrancabermeja');
    expect(store.page()).toBe(0);
    const [request] = listRequests();
    expect(request.request.params.get('city')).toBe('Barrancabermeja');
    expect(request.request.params.get('page')).toBe('0');
    request.flush(pageResponse);
    await settle(fixture);
  });

  it('ciudad: fallo al cargar el catálogo se informa en lugar de un selector vacío', async () => {
    store.setResults([gym], 0, 5);
    const fixture = TestBed.createComponent(GymsComponent);
    fixture.detectChanges();
    httpMock
      .match((request) => request.url.endsWith('/api/v1/gyms/cities'))
      .forEach((request) =>
        request.flush(new Error('boom'), { status: 500, statusText: 'Server Error' }),
      );
    await settle(fixture);

    expect(fixture.componentInstance.citiesError()).toBeTrue();
    expect(fixture.nativeElement.querySelector('.cities-error')).not.toBeNull();
  });
});
