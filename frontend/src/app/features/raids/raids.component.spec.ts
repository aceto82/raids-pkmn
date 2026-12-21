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
import type { Gym } from '@features/gyms/models/gym';
import { Raid, RaidPage, RaidRealtimeEvent, toIsoWithOffset } from '@features/raids/models/raid';

describe('RaidsComponent', () => {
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
    ) => { url: string; params: Record<string, number> };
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

  /** Peticiones del listado pendientes (se retiran de la cola al extraerlas). */
  const listRequests = () =>
    httpMock.match((request) => request.method === 'GET' && request.url.endsWith('/api/v1/raids'));

  /**
   * Refresca el ciclo de cambios y drena los microtasks: el recurso materializa su
   * petición y entrega la respuesta ya resuelta de forma asíncrona.
   */
  const settle = async () => {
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
    // Retornos por defecto para que cualquier clic en confirmar/quitar tenga
    // una respuesta; los tests que necesiten otro comportamiento la sobreescriben.
    raidsServiceMock = {
      // El listado lo consume `httpResource` con HttpClient: el mock solo aporta el
      // descriptor de petición y la respuesta se resuelve con HttpTestingController.
      listRaidsRequest: (page: number, size: number) => ({
        url: '/api/v1/raids',
        params: { page, size },
      }),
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
        provideNoopAnimations(),
      ],
    });
    httpMock = TestBed.inject(HttpTestingController);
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
    expect(text).toContain('2 confirmados');
    // Badges del jefe oscuro y tipos con sus etiquetas en español.
    expect(text).toContain('Oscuro');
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

    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '9 confirmados',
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
    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '3 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Quitar confirmación',
    );
  });

  it('quitar confirmación decrementa el conteo y el botón vuelve a confirmar', async () => {
    raidsServiceMock.unconfirmAttendance.and.returnValue(
      of({ ...raid, confirmedCount: 2, confirmedByMe: false }),
    );
    await create([{ ...raid, confirmedCount: 3, confirmedByMe: true }]);

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(raidsServiceMock.unconfirmAttendance).toHaveBeenCalledWith('raid-1');
    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '2 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Confirmar asistencia',
    );
  });

  it('revierte la confirmación optimista y avisa si el servidor falla', async () => {
    raidsServiceMock.confirmAttendance.and.returnValue(throwError(() => ({ status: 500 })));
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.raid-count')?.textContent).toContain(
      '2 confirmados',
    );
    expect(fixture.nativeElement.querySelector('.confirm-button')?.textContent).toContain(
      'Confirmar asistencia',
    );
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('el clic en confirmar no abre el modal de mapa', async () => {
    await create();

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();

    expect(dialogOpen).not.toHaveBeenCalled();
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

  it('el clic en la tarjeta abre el modal de mapa con la raid', async () => {
    await create();

    (fixture.nativeElement.querySelector('.raid-card') as HTMLElement).click();

    expect(dialogOpen).toHaveBeenCalledOnceWith(
      RaidMapModalComponent,
      jasmine.objectContaining({ data: { raid } }),
    );
  });
});
