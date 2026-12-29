import { Mock } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { PlatformLocation } from '@angular/common';
import { NavigationEnd, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Subject } from 'rxjs';

import { environment } from '@env/environment';
import type { Raid } from '@features/raids/models/raid';
import { RaidRealtimeService } from './raid-realtime.service';
import { AuthNavigationService } from '@core/http/auth-navigation.service';

/**
 * EventSource falso para los tests: registra los listeners por nombre de evento
 * y permite emitarlos manualmente (change add-raid-persistence-and-realtime).
 */
class FakeEventSource {
  static readonly CONNECTING = 0;
  static readonly OPEN = 1;
  static readonly CLOSED = 2;

  static instances: FakeEventSource[] = [];

  url: string;
  options: unknown;
  onopen: (() => void) | null = null;
  onerror: (() => void) | null = null;
  closed = false;
  readyState = FakeEventSource.CONNECTING;

  private listeners = new Map<string, Set<(event: Event) => void>>();

  constructor(url: string, options?: unknown) {
    this.url = url;
    this.options = options;
    FakeEventSource.instances.push(this);
  }

  addEventListener(type: string, fn: (event: Event) => void): void {
    const set = this.listeners.get(type) ?? new Set<(event: Event) => void>();
    set.add(fn);
    this.listeners.set(type, set);
  }

  emit(type: string, data: unknown): void {
    const event = { data: JSON.stringify(data) } as unknown as Event;
    for (const fn of this.listeners.get(type) ?? []) {
      fn(event);
    }
  }

  /** Emite un evento con datos crudos (para simular payloads malformados). */
  emitRaw(type: string, rawData: string): void {
    const event = { data: rawData } as unknown as Event;
    for (const fn of this.listeners.get(type) ?? []) {
      fn(event);
    }
  }

  open(): void {
    this.readyState = FakeEventSource.OPEN;
    this.onopen?.();
  }

  /** Simula un error de conexión; por defecto deja la conexión en CLOSED (error HTTP). */
  fail(state: number = FakeEventSource.CLOSED): void {
    this.readyState = state;
    this.onerror?.();
  }

  close(): void {
    this.readyState = FakeEventSource.CLOSED;
    this.closed = true;
  }
}

describe('RaidRealtimeService', () => {
  let service: RaidRealtimeService;
  let source: FakeEventSource;
  let routerMock: { url: string; navigate: Mock; events: Subject<unknown> };
  let platformLocationMock: { pathname: string };
  let snackBarOpen: Mock;
  let snackBarAction: Subject<void>;
  let fetchSpy: Mock;
  let authNavGoToLogin: Mock;
  const originalEventSource = window.EventSource;
  const originalFetch = window.fetch;

  const raid: Raid = {
    id: 'raid-1',
    gym: {
      id: 'gym-1',
      name: 'Gimnasio Norte',
      address: 'Av. Siempreviva 742',
      city: 'Barrancabermeja',
      coordinates: { latitude: 7.06, longitude: -73.85 },
      status: 'ACTIVO',
    },
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic'],
    bossShiny: false,
    bossDark: false,
    sprites: null,
    level: null,
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: '2026-06-27T15:30:00-05:00',
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  /**
   * Inyecta el servicio y devuelve su EventSource falso. Las rutas autenticadas
   * conectan al crearlo, así que la última instancia siempre existe; en la vista
   * pública no se conecta y los tests consultan `FakeEventSource.instances`.
   */
  function startService(url = '/'): FakeEventSource {
    // La política inicial se decide con el `pathname` real del navegador
    // (en el bootstrap `router.url` aún es `/`), así que ambos mocks quedan
    // sincronizados con la URL simulada.
    platformLocationMock.pathname = url;
    routerMock.url = url;
    TestBed.inject(RaidRealtimeService);
    source = FakeEventSource.instances[FakeEventSource.instances.length - 1]!;
    service = TestBed.inject(RaidRealtimeService);
    return source;
  }

  /** Simula una navegación completada hacia `url`. */
  function navigateTo(url: string): void {
    platformLocationMock.pathname = url;
    routerMock.url = url;
    routerMock.events.next(new NavigationEnd(0, url, url));
  }

  /**
   * Deja correr las microtasks pendientes: la sonda de sesión encadena promesas
   * (fetch → then/catch) que el reloj falso de Vitest no controla.
   */
  const flushMicrotasks = async (): Promise<void> => {
    for (let i = 0; i < 5; i++) {
      await Promise.resolve();
    }
  };

  beforeEach(() => {
    FakeEventSource.instances = [];
    (window as unknown as { EventSource: unknown }).EventSource = FakeEventSource;
    vi.useFakeTimers();

    // La sonda de sesión (design D2 del change harden-frontend-open-findings) usa
    // fetch: se mockea para controlar la respuesta de cada test.
    fetchSpy = vi
      .fn()
      .mockImplementation(() => Promise.resolve(new Response(null, { status: 200 })));
    (window as unknown as { fetch: unknown }).fetch = fetchSpy;

    routerMock = { url: '/', navigate: vi.fn(), events: new Subject<unknown>() };
    platformLocationMock = { pathname: '/' };
    snackBarAction = new Subject<void>();
    snackBarOpen = vi.fn().mockReturnValue({ onAction: () => snackBarAction });
    authNavGoToLogin = vi.fn();

    TestBed.configureTestingModule({
      providers: [
        { provide: Router, useValue: routerMock },
        { provide: PlatformLocation, useValue: platformLocationMock },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        {
          provide: AuthNavigationService,
          useValue: { goToLogin: authNavGoToLogin, getLoginUrl: () => '' },
        },
      ],
    });
  });

  afterEach(() => {
    (window as unknown as { EventSource: unknown }).EventSource = originalEventSource;
    (window as unknown as { fetch: unknown }).fetch = originalFetch;
    vi.useRealTimers();
  });

  it('abre el EventSource al stream del backend con credenciales', () => {
    startService();

    expect(FakeEventSource.instances.length).toBe(1);
    expect(source.url).toBe(`${environment.backendUrl}/api/v1/raids/stream`);
    expect(source.options).toEqual({ withCredentials: true });
  });

  it('marca conectado al abrir y no emite resync en la primera apertura', () => {
    startService();
    const resyncSpy = vi.fn();
    service.resync.subscribe(resyncSpy);

    source.open();

    expect(service.isConnected()).toBeTruthy();
    expect(resyncSpy).not.toHaveBeenCalled();
  });

  it('emite resync cuando se reconecta tras la apertura inicial', () => {
    startService();
    const resyncSpy = vi.fn();
    service.resync.subscribe(resyncSpy);

    source.open();
    source.fail();
    expect(service.isConnected()).toBeFalsy();
    source.open();

    expect(service.isConnected()).toBeTruthy();
    expect(resyncSpy).toHaveBeenCalledTimes(1);
  });

  it('isOffline es false antes de la primera conexión y durante la conexión activa', () => {
    startService();
    expect(service.isOffline()).toBeFalsy();

    source.open();
    expect(service.isOffline()).toBeFalsy();
  });

  it('isOffline es true tras una caída y false al restablecerse', () => {
    startService();
    source.open();

    source.fail();
    expect(service.isOffline()).toBeTruthy();

    source.open();
    expect(service.isOffline()).toBeFalsy();
  });

  it('reintenta la conexión cuando la source muere en CLOSED', async () => {
    startService();
    source.open();
    source.fail();
    expect(FakeEventSource.instances.length).toBe(1);

    // La sonda de sesión resuelve 200 (sesión válida) y entonces se programa el backoff.
    await flushMicrotasks();
    vi.advanceTimersByTime(RaidRealtimeService.RECONNECT_DELAY_INITIAL_MS);

    // Se recreó la conexión y la anterior quedó cerrada.
    expect(FakeEventSource.instances.length).toBe(2);
    const retry = FakeEventSource.instances[1];
    expect(retry.url).toBe(`${environment.backendUrl}/api/v1/raids/stream`);
    expect(source.closed).toBeTruthy();
  });

  it('el backoff crece ×2 hasta el tope de 30 s', async () => {
    startService();
    source.open();

    source.fail();
    await flushMicrotasks(); // sonda 200 → backoff inicial
    vi.advanceTimersByTime(2000);
    expect(FakeEventSource.instances.length).toBe(2);
    FakeEventSource.instances[1].fail();
    await flushMicrotasks();
    vi.advanceTimersByTime(4000);
    expect(FakeEventSource.instances.length).toBe(3);
    FakeEventSource.instances[2].fail();
    await flushMicrotasks();
    vi.advanceTimersByTime(8000);
    expect(FakeEventSource.instances.length).toBe(4);
    FakeEventSource.instances[3].fail();
    await flushMicrotasks();
    vi.advanceTimersByTime(16000);
    expect(FakeEventSource.instances.length).toBe(5);

    // El siguiente reintento respeta el tope: 30 s, no 32 s.
    FakeEventSource.instances[4].fail();
    await flushMicrotasks();
    vi.advanceTimersByTime(RaidRealtimeService.RECONNECT_DELAY_MAX_MS - 1);
    expect(FakeEventSource.instances.length).toBe(5);
    vi.advanceTimersByTime(1);
    expect(FakeEventSource.instances.length).toBe(6);
  });

  it('la sonda de sesión se lanza contra la URL del stream con credenciales', async () => {
    startService();
    source.open();
    source.fail();
    await flushMicrotasks();

    expect(fetchSpy).toHaveBeenCalledWith(
      `${environment.backendUrl}/api/v1/raids/stream`,
      expect.objectContaining({ credentials: 'include' }),
    );
  });

  it('ante 401 de la sonda cierra el stream y redirige al login sin reintentar', async () => {
    fetchSpy.mockImplementation(() => Promise.resolve(new Response(null, { status: 401 })));
    startService();
    source.open();
    source.fail();
    await flushMicrotasks();

    expect(authNavGoToLogin).toHaveBeenCalledTimes(1);
    expect(authNavGoToLogin).toHaveBeenCalledWith();
    expect(source.closed).toBeTruthy();

    // Ningún reintento pendiente: ni siquiera tras varios intervalos de backoff.
    vi.advanceTimersByTime(120000);
    expect(FakeEventSource.instances.length).toBe(1);
  });

  it('ante otro estado de la sonda (503) conserva el backoff', async () => {
    fetchSpy.mockImplementation(() => Promise.resolve(new Response(null, { status: 503 })));
    startService();
    source.open();
    source.fail();
    await flushMicrotasks();

    expect(authNavGoToLogin).not.toHaveBeenCalled();
    vi.advanceTimersByTime(RaidRealtimeService.RECONNECT_DELAY_INITIAL_MS);
    expect(FakeEventSource.instances.length).toBe(2);
  });

  it('ante timeout de la sonda conserva el backoff', async () => {
    // Fetch que nunca resuelve por sí solo: solo se rechaza al abortarse la sonda.
    fetchSpy.mockImplementation(
      (_url: string, options?: { signal?: AbortSignal }) =>
        new Promise<Response>((_resolve, reject) => {
          options?.signal?.addEventListener('abort', () =>
            reject(new DOMException('The operation was aborted.', 'AbortError')),
          );
        }),
    );
    startService();
    source.open();
    source.fail();

    // El timeout de la sonda (5 s) la aborta; el catch conserva la reconexión.
    vi.advanceTimersByTime(RaidRealtimeService.SESSION_PROBE_TIMEOUT_MS);
    await flushMicrotasks();
    vi.advanceTimersByTime(RaidRealtimeService.RECONNECT_DELAY_INITIAL_MS);

    expect(authNavGoToLogin).not.toHaveBeenCalled();
    expect(FakeEventSource.instances.length).toBe(2);
  });

  it('no lanza una segunda sonda mientras la primera está en curso', async () => {
    let resolveFetch!: (response: Response) => void;
    fetchSpy.mockImplementation(
      () =>
        new Promise<Response>((resolve) => {
          resolveFetch = resolve;
        }),
    );
    startService();
    source.open();
    source.fail();
    source.fail();
    expect(fetchSpy).toHaveBeenCalledTimes(1);

    // Al resolverse la sonda se libera el flag: un nuevo error vuelve a sondear.
    resolveFetch(new Response(null, { status: 503 }));
    await flushMicrotasks();
    source.fail();
    expect(fetchSpy).toHaveBeenCalledTimes(2);
  });

  it('expone events y resync como Observable, no como Subject', () => {
    startService();
    expect(service.events).not.toBeInstanceOf(Subject);
    expect(service.resync).not.toBeInstanceOf(Subject);
  });

  it('no programa reintentos cuando la conexión queda en CONNECTING', () => {
    startService();
    source.open();
    // Error de red: EventSource reintenta por su cuenta; el servicio no interfiere.
    source.fail(FakeEventSource.CONNECTING);

    vi.advanceTimersByTime(60000);

    expect(FakeEventSource.instances.length).toBe(1);
  });

  it('no reintenta después de destruir el servicio', async () => {
    startService();
    source.open();
    source.fail(); // sonda de sesión en vuelo
    service.ngOnDestroy();
    await flushMicrotasks(); // la sonda resuelve, pero el servicio ya está destruido

    vi.advanceTimersByTime(60000);

    expect(FakeEventSource.instances.length).toBe(1);
    expect(source.closed).toBeTruthy();
  });

  it('propaga raid_created en events', () => {
    startService();
    const received: unknown[] = [];
    service.events.subscribe((event) => received.push(event));

    source.emit('raid_created', raid);

    expect(received).toEqual([{ type: 'raid_created', data: raid }]);
  });

  it('omite un evento con payload inválido sin romper el stream', () => {
    startService();
    const received: unknown[] = [];
    const warnSpy = vi.spyOn(console, 'warn');
    service.events.subscribe((event) => received.push(event));

    source.emitRaw('raid_created', '{no-es-json');

    expect(received.length).toBe(0);
    expect(warnSpy).toHaveBeenCalledTimes(1);
    expect(warnSpy.mock.lastCall![0]).toContain('raid_created');

    // Un evento válido posterior se procesa con normalidad.
    source.emit('raid_created', raid);
    expect(received).toEqual([{ type: 'raid_created', data: raid }]);
  });

  it('propaga raid_attendance_changed y raid_deleted en events', () => {
    startService();
    const received: unknown[] = [];
    service.events.subscribe((event) => received.push(event));

    source.emit('raid_attendance_changed', { raidId: 'raid-1', confirmedCount: 5 });
    source.emit('raid_deleted', { raidId: 'raid-1' });

    expect(received).toEqual([
      { type: 'raid_attendance_changed', data: { raidId: 'raid-1', confirmedCount: 5 } },
      { type: 'raid_deleted', data: { raidId: 'raid-1' } },
    ]);
  });

  it('notifica en singular una raid nueva fuera de /raids tras la ventana de ráfaga', () => {
    startService('/');
    const events: unknown[] = [];
    service.events.subscribe((event) => events.push(event));

    source.emit('raid_created', raid);
    expect(snackBarOpen).not.toHaveBeenCalled();

    vi.advanceTimersByTime(RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS);

    expect(snackBarOpen).toHaveBeenCalledTimes(1);
    expect(snackBarOpen.mock.lastCall![0]).toBe('1 raid nueva convocada');
    // El evento se propaga igualmente para que la lista se actualice.
    expect(events.length).toBe(1);
  });

  it('agrupa varias raids nuevas en una sola notificación con la cantidad', () => {
    startService('/');

    source.emit('raid_created', raid);
    vi.advanceTimersByTime(1000);
    source.emit('raid_created', { ...raid, id: 'raid-2' });
    vi.advanceTimersByTime(1000);
    source.emit('raid_created', { ...raid, id: 'raid-3' });

    vi.advanceTimersByTime(RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS);

    expect(snackBarOpen).toHaveBeenCalledTimes(1);
    expect(snackBarOpen.mock.lastCall![0]).toBe('3 raids nuevas convocadas');
  });

  it('no notifica si el usuario está en la pantalla /raids', () => {
    startService('/raids');
    const events: unknown[] = [];
    service.events.subscribe((event) => events.push(event));

    source.emit('raid_created', raid);
    vi.advanceTimersByTime(RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS + 1000);

    expect(snackBarOpen).not.toHaveBeenCalled();
    // La lista se actualiza por el evento propagado.
    expect(events.length).toBe(1);
  });

  it('la acción "Ver" del snackbar navega a /raids', () => {
    startService('/');

    source.emit('raid_created', raid);
    vi.advanceTimersByTime(RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS);

    snackBarAction.next();

    expect(routerMock.navigate).toHaveBeenCalledWith(['/raids']);
  });

  // --- Vista pública de una raid (change add-public-raid-share-view, task 4.2) ---

  it('no abre el stream al aterrizar en el detalle público de una raid', () => {
    startService('/raids/abc-123');

    expect(FakeEventSource.instances.length).toBe(0);
  });

  it('cierra el stream al navegar al detalle público y lo reabre al salir', () => {
    startService('/');
    source.open();

    navigateTo('/raids/abc-123');
    expect(source.closed).toBeTruthy();
    expect(service.isConnected()).toBe(false);

    // Al salir de la vista pública el stream vuelve a abrirse: el usuario que
    // navega al listado sí tiene sesión que sondear.
    navigateTo('/raids');
    expect(FakeEventSource.instances.length).toBe(2);
  });

  it('al destruirse cierra la conexión y limpia el temporizador', () => {
    startService('/');

    source.emit('raid_created', raid);
    service.ngOnDestroy();

    expect(source.closed).toBeTruthy();
    // Tras destruirse, el temporizador pendiente no debe abrir el snackbar.
    vi.advanceTimersByTime(RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS + 1000);
    expect(snackBarOpen).not.toHaveBeenCalled();
  });
});
