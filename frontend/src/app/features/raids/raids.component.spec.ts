import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MatDialog } from '@angular/material/dialog';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Subject, of, throwError } from 'rxjs';

import { RaidsComponent } from './raids.component';
import { RaidMapModalComponent } from './raid-map-modal.component';
import { RaidsService } from '@features/raids/raids.service';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';
import { RaidListStore } from '@features/raids/raid-list.store';
import { LocationStore } from '@core/geolocation/location.store';
import {
  GeolocationService,
  type GeoPosition,
  type NearbyFilter,
} from '@core/geolocation/geolocation.service';
import type { Gym } from '@features/gyms/models/gym';
import { Raid, RaidPage, RaidRealtimeEvent, toIsoWithOffset } from '@features/raids/models/raid';

/** Falso servicio de geolocalización configurable por test. */
class GeolocationServiceStub extends GeolocationService {
  supported = true;
  position: GeoPosition = { latitude: 7.06, longitude: -73.85 };
  error: unknown = null;

  override isSupported(): boolean {
    return this.supported;
  }

  override getCurrentPosition(): Promise<GeoPosition> {
    return this.error === null ? Promise.resolve(this.position) : Promise.reject(this.error);
  }
}

describe('RaidsComponent', () => {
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
    raidTime: toIsoWithOffset(new Date(2026, 5, 27, 15, 30)),
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  let raidsServiceMock: {
    listRaidsRequest: (
      page: number,
      size: number,
      city?: string,
      nearby?: NearbyFilter,
    ) => { url: string; params: Record<string, string | number> };
    listCitiesRequest: () => { url: string };
    confirmAttendance: jasmine.Spy;
    unconfirmAttendance: jasmine.Spy;
    deleteRaid: jasmine.Spy;
  };
  let events: Subject<RaidRealtimeEvent>;
  let resync: Subject<void>;
  let dialogOpen: jasmine.Spy;
  let snackBarOpen: jasmine.Spy;
  let httpMock: HttpTestingController;
  let fixture: ComponentFixture<RaidsComponent>;
  let geolocation: GeolocationServiceStub;
  let locationStore: InstanceType<typeof LocationStore>;

  /** Peticiones del listado pendientes (se retiran de la cola al extraerlas). */
  const listRequests = () =>
    httpMock.match((request) => request.method === 'GET' && request.url.endsWith('/api/v1/raids'));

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
  const settle = async () => {
    flushCities();
    fixture.detectChanges();
    await Promise.resolve();
    fixture.detectChanges();
  };

  /** Monta el componente y resuelve la primera página del listado. */
  async function create(list: Raid[] = [raid], totalPages = 1): Promise<void> {
    const page: RaidPage = {
      content: list,
      totalPages,
      totalElements: list.length,
      pageNumber: 0,
      pageSize: 8,
    };
    const created = TestBed.createComponent(RaidsComponent);
    fixture = created;
    created.detectChanges();
    listRequests()[0].flush(page);
    await settle();
  }

  beforeEach(() => {
    events = new Subject<RaidRealtimeEvent>();
    resync = new Subject<void>();
    geolocation = new GeolocationServiceStub();
    // Retornos por defecto para que cualquier clic en confirmar/quitar tenga
    // una respuesta; los tests que necesiten otro comportamiento la sobreescriben.
    raidsServiceMock = {
      // El listado lo consume `httpResource` con HttpClient: el mock solo aporta el
      // descriptor de petición y la respuesta se resuelve con HttpTestingController.
      listRaidsRequest: (page: number, size: number, city?: string, nearby?: NearbyFilter) => {
        const params: Record<string, string | number> = { page, size };
        if (nearby) {
          params['lat'] = nearby.lat;
          params['lng'] = nearby.lng;
          params['radiusKm'] = nearby.radiusKm;
        } else if (city) {
          params['city'] = city;
        }
        return { url: '/api/v1/raids', params };
      },
      listCitiesRequest: () => ({ url: '/api/v1/gyms/cities' }),
      confirmAttendance: jasmine
        .createSpy('confirmAttendance')
        .and.returnValue(of({ ...raid, confirmedCount: 3, confirmedByMe: true })),
      unconfirmAttendance: jasmine
        .createSpy('unconfirmAttendance')
        .and.returnValue(of({ ...raid, confirmedCount: 2, confirmedByMe: false })),
      deleteRaid: jasmine.createSpy('deleteRaid').and.returnValue(of(undefined)),
    };
    dialogOpen = jasmine.createSpy('open');
    snackBarOpen = jasmine.createSpy('open');
    TestBed.configureTestingModule({
      imports: [RaidsComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: RaidsService, useValue: raidsServiceMock },
        { provide: RaidRealtimeService, useValue: { events, resync } },
        { provide: MatDialog, useValue: { open: dialogOpen } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        // El store de ubicación inyecta el servicio: se falsa para no depender
        // del navegador en los tests del filtro de cercanía.
        { provide: GeolocationService, useValue: geolocation },
        provideNoopAnimations(),
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
    locationStore = TestBed.inject(LocationStore);
  });

  afterEach(() => {
    fixture?.destroy();
    // Las peticiones canceladas al destruir el componente no se pueden resolver.
    httpMock.verify({ ignoreCancelled: true });
  });

  it('muestra las raids activas con jefe, gimnasio, hora y confirmados', async () => {
    await create();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mewtwo');
    expect(text).toContain('Gimnasio Norte');
    expect(text).toContain('Av. Siempreviva 742');
    expect(text).toContain('Nivel 5');
    expect(text).toContain('3:30 PM');
    expect(text).toContain('2 de 20');
    // Badges del jefe oscuro (icono "Osc", tooltip "Oscuro") y tipos con sus etiquetas en español.
    expect(text).toContain('Osc');
    expect(text).toContain('Psíquico');
    expect(text).toContain('Lucha');
  });

  it('muestra el estado vacío cuando no hay raids activas', async () => {
    await create([]);

    expect(fixture.nativeElement.textContent).toContain('No hay raids convocadas por ahora.');
  });

  it('no muestra el botón de eliminar cuando la raid no es del usuario actual', async () => {
    await create();

    expect(fixture.nativeElement.querySelector('.delete-button')).toBeNull();
  });

  it('muestra el botón de eliminar al creador y elimina la raid de la lista', async () => {
    await create([{ ...raid, canDelete: true }]);

    const button = fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement;
    expect(button).toBeTruthy();
    button.click();
    fixture.detectChanges();

    expect(raidsServiceMock.deleteRaid).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.raid-card')).toBeNull();
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('restaura la raid y avisa si eliminar falla', async () => {
    raidsServiceMock.deleteRaid.and.returnValue(throwError(() => ({ status: 500 })));
    await create([{ ...raid, canDelete: true }]);

    const button = fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement;
    button.click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.raid-card')).not.toBeNull();
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('muestra el estado de error si falla la carga', async () => {
    fixture = TestBed.createComponent(RaidsComponent);
    fixture.detectChanges();

    listRequests()[0].flush(null, { status: 500, statusText: 'Server Error' });
    await settle();

    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar la lista de raids.');
  });

  it('muestra el spinner mientras carga', async () => {
    fixture = TestBed.createComponent(RaidsComponent);
    fixture.detectChanges();
    await settle();

    expect(fixture.nativeElement.querySelector('mat-spinner')).not.toBeNull();
  });

  it('recarga la página visible cuando llega raid_created', async () => {
    await create();

    events.next({ type: 'raid_created', data: { ...raid, id: 'raid-2', bossName: 'Rayquaza' } });
    await settle();

    // Con paginación en servidor la raid nueva puede caer en cualquier página:
    // el componente recarga la página visible en vez de insertarla a mano.
    const [request] = listRequests();
    expect(request).toBeTruthy();
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('8');
  });

  it('actualiza el conteo cuando llega raid_attendance_changed', async () => {
    await create();

    events.next({ type: 'raid_attendance_changed', data: { raidId: 'raid-1', confirmedCount: 9 } });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.progress-count')?.textContent).toContain(
      '9 de 20',
    );
  });

  it('quita la tarjeta cuando llega raid_deleted', async () => {
    await create();

    events.next({ type: 'raid_deleted', data: { raidId: 'raid-1' } });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelectorAll('.raid-card').length).toBe(0);
    expect(fixture.nativeElement.textContent).toContain('No hay raids convocadas por ahora.');
  });

  it('recarga la lista cuando el stream se resincroniza', async () => {
    await create();

    resync.next();
    await settle();

    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('0');
  });

  it('pausa el sondeo con la pestaña oculta y resincroniza al volver', async () => {
    const clearIntervalSpy = spyOn(window, 'clearInterval');
    // `document.hidden` se redefine con un getter controlado por el test y se
    // elimina al final para restaurar el getter original del prototype.
    let hidden = false;
    Object.defineProperty(document, 'hidden', { get: () => hidden, configurable: true });
    try {
      await create();
      clearIntervalSpy.calls.reset();

      // Pestaña oculta: el sondeo de respaldo queda pausado (se limpia el temporizador).
      hidden = true;
      document.dispatchEvent(new Event('visibilitychange'));
      expect(clearIntervalSpy).toHaveBeenCalled();

      // Vuelve a ser visible: resincroniza la lista con el servidor (misma vía
      // que la resincronización del stream: recarga de la página visible).
      hidden = false;
      document.dispatchEvent(new Event('visibilitychange'));
      await settle();

      const [request] = listRequests();
      expect(request).toBeTruthy();
      expect(request.request.params.get('page')).toBe('0');
    } finally {
      Reflect.deleteProperty(document, 'hidden');
    }
  });

  it('no muestra el paginador cuando hay una sola página', async () => {
    await create();

    expect(fixture.nativeElement.querySelector('.pager')).toBeNull();
  });

  it('muestra el paginador y navega a la página siguiente consultando el backend', async () => {
    await create([raid], 3);

    const pager = fixture.nativeElement.querySelector('.pager');
    expect(pager).not.toBeNull();

    const nextButton = fixture.nativeElement.querySelector(
      '.pager [aria-label="Página siguiente"]',
    ) as HTMLButtonElement;
    nextButton.click();
    await settle();

    const [request] = listRequests();
    expect(request.request.params.get('page')).toBe('1');
    expect(fixture.componentInstance.page()).toBe(1);
  });

  it('acota la navegación a las páginas existentes', async () => {
    await create([raid], 2);

    fixture.componentInstance.gotoPage(99);
    await settle();

    expect(fixture.componentInstance.page()).toBe(1);
    expect(listRequests()[0].request.params.get('page')).toBe('1');
  });

  it('confirmar asistencia incrementa el conteo y el botón pasa a quitar', async () => {
    raidsServiceMock.confirmAttendance.and.returnValue(
      of({ ...raid, confirmedCount: 3, confirmedByMe: true }),
    );
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(raidsServiceMock.confirmAttendance).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.progress-count')?.textContent).toContain(
      '3 de 20',
    );
    expect(
      (fixture.nativeElement.querySelector('.confirm-button') as HTMLElement | null)?.getAttribute(
        'aria-label',
      ),
    ).toBe('Quitar confirmación');
  });

  it('quitar confirmación decrementa el conteo y el botón vuelve a confirmar', async () => {
    raidsServiceMock.unconfirmAttendance.and.returnValue(
      of({ ...raid, confirmedCount: 2, confirmedByMe: false }),
    );
    await create([{ ...raid, confirmedCount: 3, confirmedByMe: true }]);

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(raidsServiceMock.unconfirmAttendance).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.progress-count')?.textContent).toContain(
      '2 de 20',
    );
    expect(
      (fixture.nativeElement.querySelector('.confirm-button') as HTMLElement | null)?.getAttribute(
        'aria-label',
      ),
    ).toBe('Confirmar asistencia');
  });

  it('revierte la confirmación optimista y avisa si el servidor falla', async () => {
    raidsServiceMock.confirmAttendance.and.returnValue(throwError(() => ({ status: 500 })));
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.progress-count')?.textContent).toContain(
      '2 de 20',
    );
    expect(
      (fixture.nativeElement.querySelector('.confirm-button') as HTMLElement | null)?.getAttribute(
        'aria-label',
      ),
    ).toBe('Confirmar asistencia');
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('el clic en confirmar no abre el modal de mapa', async () => {
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();

    expect(dialogOpen).not.toHaveBeenCalled();
  });

  it('descarta la confirmación en vuelo al destruir el componente', async () => {
    // La petición queda en vuelo (Subject pendiente) y resuelve después de la
    // destrucción: si el handler sobreviviera, upsertRaid pondría el conteo en 99.
    const confirmSubject = new Subject<Raid>();
    raidsServiceMock.confirmAttendance.and.returnValue(confirmSubject.asObservable());
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.destroy();

    // La respuesta llega tras la destrucción del componente.
    confirmSubject.next({ ...raid, confirmedCount: 99, confirmedByMe: true });
    confirmSubject.complete();

    expect(TestBed.inject(RaidListStore).entities()[0]?.confirmedCount).toBe(3);
  });

  it('descarta el borrado en vuelo al destruir el componente', async () => {
    // La petición queda en vuelo y resuelve después de la destrucción: el next
    // del borrado no debe abrir el snackbar sobre un componente destruido.
    const deleteSubject = new Subject<void>();
    raidsServiceMock.deleteRaid.and.returnValue(deleteSubject.asObservable());
    await create([{ ...raid, canDelete: true }]);

    (fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement).click();
    fixture.destroy();

    deleteSubject.next();
    deleteSubject.complete();

    expect(snackBarOpen).not.toHaveBeenCalled();
  });

  it('ignora el segundo clic en eliminar mientras el borrado está en vuelo', async () => {
    // El borrado queda en vuelo: un segundo clic no envía otra petición ni
    // duplica la notificación de resultado.
    const deleteSubject = new Subject<void>();
    raidsServiceMock.deleteRaid.and.returnValue(deleteSubject.asObservable());
    await create([{ ...raid, canDelete: true }]);

    const button = fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement;
    button.click();
    button.click();

    expect(raidsServiceMock.deleteRaid).toHaveBeenCalledTimes(1);

    deleteSubject.next();
    deleteSubject.complete();
    expect(snackBarOpen).toHaveBeenCalledTimes(1);
  });

  it('limpia el temporizador de refresco al destruir el componente', async () => {
    const clearIntervalSpy = spyOn(window, 'clearInterval');
    await create();

    fixture.destroy();

    expect(clearIntervalSpy).toHaveBeenCalled();
  });

  it('no actualiza la lista tras destruir el componente', async () => {
    await create();

    fixture.destroy();
    events.next({ type: 'raid_attendance_changed', data: { raidId: 'raid-1', confirmedCount: 9 } });

    // La suscripción al stream se cancela en ngOnDestroy: ningún evento sobrevive.
    expect(fixture.componentInstance.raids()[0].confirmedCount).toBe(2);
  });

  it('ciudad: al elegir una ciudad consulta con city y resetea la página', async () => {
    await create([], 3);
    fixture.componentInstance.gotoPage(1);
    await settle();
    listRequests().forEach((request) =>
      request.flush({
        content: [],
        totalPages: 3,
        totalElements: 0,
        pageNumber: 1,
        pageSize: 8,
      }),
    );
    fixture.componentInstance.onCityChange('Barrancabermeja');
    await settle();

    expect(fixture.componentInstance.city()).toBe('Barrancabermeja');
    expect(fixture.componentInstance.page()).toBe(0);
    const [request] = listRequests();
    expect(request.request.params.get('city')).toBe('Barrancabermeja');
    expect(request.request.params.get('page')).toBe('0');
    request.flush({ content: [], totalPages: 1, totalElements: 0, pageNumber: 0, pageSize: 8 });
    await settle();
  });

  it('ciudad: raid_created de otra ciudad no aparece al recargar con el filtro activo', async () => {
    await create();
    fixture.componentInstance.onCityChange('Barrancabermeja');
    await settle();
    listRequests().forEach((request) =>
      request.flush({
        content: [raid],
        totalPages: 1,
        totalElements: 1,
        pageNumber: 0,
        pageSize: 8,
      }),
    );
    await settle();

    events.next({
      type: 'raid_created',
      data: { ...raid, id: 'raid-2', gym: { ...gym, city: 'Bucaramanga' } },
    });
    await settle();

    // La recarga reaplica el filtro: la petición lleva city y solo vuelve la página filtrada.
    const [request] = listRequests();
    expect(request.request.params.get('city')).toBe('Barrancabermeja');
    request.flush({ content: [raid], totalPages: 1, totalElements: 1, pageNumber: 0, pageSize: 8 });
    await settle();
    expect(fixture.componentInstance.raids().map((item) => item.id)).toEqual(['raid-1']);
  });

  it('ciudad: raid_created de la ciudad filtrada actualiza la lista sin recargar la pantalla', async () => {
    await create();
    fixture.componentInstance.onCityChange('Barrancabermeja');
    await settle();
    listRequests().forEach((request) =>
      request.flush({
        content: [raid],
        totalPages: 1,
        totalElements: 1,
        pageNumber: 0,
        pageSize: 8,
      }),
    );
    await settle();

    const matching = { ...raid, id: 'raid-2', gym: { ...gym, city: 'Barrancabermeja' } };
    events.next({ type: 'raid_created', data: matching });
    await settle();

    // La recarga reaplica el filtro y la nueva raid de la ciudad activa aparece.
    const [request] = listRequests();
    expect(request.request.params.get('city')).toBe('Barrancabermeja');
    request.flush({
      content: [raid, matching],
      totalPages: 1,
      totalElements: 2,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();
    expect(fixture.componentInstance.raids().map((item) => item.id)).toEqual(['raid-1', 'raid-2']);
  });

  it('el clic en la tarjeta abre el modal de mapa con la raid', async () => {
    await create();

    (fixture.nativeElement.querySelector('.raid-card') as HTMLElement).click();

    expect(dialogOpen).toHaveBeenCalledOnceWith(
      RaidMapModalComponent,
      jasmine.objectContaining({ data: { raid } }),
    );
  });

  // --- filtro de cercanía (change add-geolocation-distance-filter) ---

  it('cercanía: al activar consulta con lat, lng y radiusKm y deshabilita la ciudad', async () => {
    await create();

    const activated = await fixture.componentInstance.onNearbyToggle(true);
    await settle();

    expect(activated).toBeTrue();
    expect(fixture.componentInstance.nearbyActive()).toBeTrue();
    expect(fixture.componentInstance.page()).toBe(0);
    const [request] = listRequests();
    expect(request.request.params.get('lat')).toBe('7.06');
    expect(request.request.params.get('lng')).toBe('-73.85');
    expect(request.request.params.get('radiusKm')).toBe('40');
    expect(request.request.params.has('city')).toBeFalse();
    const cityField = fixture.nativeElement.querySelector('#raid-city');
    expect(cityField.classList.contains('mat-mdc-select-disabled')).toBeTrue();
    request.flush({ content: [raid], totalPages: 1, totalElements: 1, pageNumber: 0, pageSize: 8 });
    await settle();
  });

  it('cercanía: cambiar el radio resetea la paginación y consulta de nuevo', async () => {
    await create();
    await fixture.componentInstance.onNearbyToggle(true);
    await settle();
    listRequests()[0].flush({
      content: [raid],
      totalPages: 3,
      totalElements: 17,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();

    fixture.componentInstance.gotoPage(1);
    await settle();
    listRequests()[0].flush({
      content: [raid],
      totalPages: 3,
      totalElements: 17,
      pageNumber: 1,
      pageSize: 8,
    });
    await settle();
    expect(fixture.componentInstance.page()).toBe(1);

    fixture.componentInstance.onRadiusChange(10);
    await settle();

    expect(fixture.componentInstance.page()).toBe(0);
    const [request] = listRequests();
    expect(request.request.params.get('radiusKm')).toBe('10');
    expect(request.request.params.get('page')).toBe('0');
    request.flush({ content: [raid], totalPages: 1, totalElements: 1, pageNumber: 0, pageSize: 8 });
    await settle();
  });

  it('cercanía: permiso denegado muestra aviso, deshabilita el control y mantiene el listado', async () => {
    geolocation.error = { code: 1 };
    await create();

    const activated = await fixture.componentInstance.onNearbyToggle(true);
    await settle();

    expect(activated).toBeFalse();
    expect(fixture.componentInstance.nearbyActive()).toBeFalse();
    expect(fixture.componentInstance.nearbyWarning()).toContain('No pudimos obtener tu ubicación');
    expect(fixture.nativeElement.querySelector('.nearby-warning')).not.toBeNull();
    const toggle = fixture.nativeElement.querySelector('#raid-nearby input') as HTMLInputElement;
    expect(toggle.disabled).toBeTrue();
    // Sin petición con parámetros de ubicación: el listado sin filtro se mantiene.
    expect(listRequests().length).toBe(0);
    expect(fixture.componentInstance.raids().map((item) => item.id)).toEqual(['raid-1']);
  });

  it('cercanía: geolocalización no disponible deshabilita el control sin intentarlo', async () => {
    geolocation.supported = false;
    const getPosition = spyOn(geolocation, 'getCurrentPosition').and.callThrough();

    await create();

    expect(fixture.componentInstance.nearbyBlocked()).toBeTrue();
    expect(fixture.componentInstance.nearbyWarning()).toBe(
      'La geolocalización no está disponible en este contexto.',
    );
    const toggle = fixture.nativeElement.querySelector('#raid-nearby input') as HTMLInputElement;
    expect(toggle.disabled).toBeTrue();

    const activated = await fixture.componentInstance.onNearbyToggle(true);
    expect(activated).toBeFalse();
    expect(getPosition).not.toHaveBeenCalled();
  });

  it('cercanía: al desactivar vuelve al listado sin filtro y habilita la ciudad', async () => {
    await create();
    await fixture.componentInstance.onNearbyToggle(true);
    await settle();
    listRequests()[0].flush({
      content: [raid],
      totalPages: 1,
      totalElements: 1,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();

    await fixture.componentInstance.onNearbyToggle(false);
    await settle();

    expect(fixture.componentInstance.nearbyActive()).toBeFalse();
    expect(fixture.componentInstance.page()).toBe(0);
    const [request] = listRequests();
    expect(request.request.params.has('lat')).toBeFalse();
    expect(request.request.params.has('lng')).toBeFalse();
    expect(request.request.params.has('radiusKm')).toBeFalse();
    const cityField = fixture.nativeElement.querySelector('#raid-city');
    expect(cityField.classList.contains('mat-mdc-select-disabled')).toBeFalse();
    request.flush({ content: [raid], totalPages: 1, totalElements: 1, pageNumber: 0, pageSize: 8 });
    await settle();
  });

  it('cercanía: raid SSE dentro del radio recarga; fuera del radio se descarta', async () => {
    await create();
    locationStore.setRadius(25);
    await fixture.componentInstance.onNearbyToggle(true);
    await settle();
    listRequests()[0].flush({
      content: [raid],
      totalPages: 1,
      totalElements: 1,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();

    // Gimnasio a ~65 km del punto del filtro: fuera del radio de 25 km.
    const farRaid: Raid = {
      ...raid,
      id: 'raid-far',
      gym: { ...gym, coordinates: { latitude: 7.5, longitude: -74.3 } },
    };
    events.next({ type: 'raid_created', data: farRaid });
    await settle();
    expect(listRequests().length).toBe(0);

    // Gimnasio a ~1,4 km del punto del filtro: dentro del radio.
    const nearRaid: Raid = {
      ...raid,
      id: 'raid-near',
      gym: { ...gym, coordinates: { latitude: 7.07, longitude: -73.86 } },
    };
    events.next({ type: 'raid_created', data: nearRaid });
    await settle();

    const [request] = listRequests();
    expect(request.request.params.get('radiusKm')).toBe('25');
    request.flush({
      content: [raid, nearRaid],
      totalPages: 1,
      totalElements: 2,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();
    expect(fixture.componentInstance.raids().map((item) => item.id)).toEqual([
      'raid-1',
      'raid-near',
    ]);
  });

  it('cercanía: la distancia del filtro activo se muestra en la tarjeta', async () => {
    await create();
    await fixture.componentInstance.onNearbyToggle(true);
    await settle();
    const [request] = listRequests();
    request.flush({
      content: [{ ...raid, distanceKm: 1.5 }],
      totalPages: 1,
      totalElements: 1,
      pageNumber: 0,
      pageSize: 8,
    });
    await settle();

    expect(fixture.nativeElement.querySelector('.meta-distance')?.textContent).toContain('1,5 km');
  });
});
