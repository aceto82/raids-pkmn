import { DestroyRef, Injectable, OnDestroy, computed, inject, signal } from '@angular/core';
import { PlatformLocation } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { filter, Subject } from 'rxjs';
import type { Observable } from 'rxjs';

import { environment } from '@env/environment';
import type { Raid, RaidRealtimeEvent } from '@features/raids/models/raid';
import { AuthNavigationService } from '@core/http/auth-navigation.service';
import { isPublicRaidPath } from '@core/routing/public-raid-route';

/**
 * Conexión en tiempo real al stream SSE de raids
 * (change add-raid-persistence-and-realtime).
 *
 * Singleton de root: abre el `EventSource` al crearse y, si la conexión muere por un
 * error HTTP, sonda la sesión con un `fetch` único: un 401 (sesión caducada) cierra
 * la conexión y redirige al login; cualquier otro error restablece con backoff acotado
 * (changes fix-auth-interceptor-401-and-sse-reconnect y harden-frontend-open-findings).
 * Expone:
 *
 * - `events`: los eventos del dominio para que la pantalla `/raids` actualice
 *   su lista sin recargar.
 * - `resync`: se emite al reconectar después de la apertura inicial, para que
 *   los consumidores re-sincronicen la lista y no pierdan eventos caídos.
 * - Notificación agrupada: cuando llega una raid nueva y el usuario está en
 *   otra pantalla, muestra un único snackbar indicando la cantidad tras una
 *   ventana de ráfaga de ~3 s.
 *
 * El stream se abre solo fuera del detalle público de una raid (change
 * add-public-raid-share-view, design D7): esa vista no requiere sesión y un 401
 * del stream redirigiría al login a un visitante anónimo.
 */
@Injectable({ providedIn: 'root' })
export class RaidRealtimeService implements OnDestroy {
  /** Ventana de ráfaga para agrupar notificaciones de raids nuevas (ms). */
  static readonly NOTIFICATION_BATCH_WINDOW_MS = 3000;
  /** Retardo inicial del backoff de reconexión del stream SSE (ms). */
  static readonly RECONNECT_DELAY_INITIAL_MS = 2000;
  /** Tope del backoff de reconexión del stream SSE (ms). */
  static readonly RECONNECT_DELAY_MAX_MS = 30000;
  /** Timeout de la sonda de sesión ante un cierre HTTP del stream (ms). */
  static readonly SESSION_PROBE_TIMEOUT_MS = 5000;

  private readonly router = inject(Router);
  private readonly platformLocation = inject(PlatformLocation);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly authNavigation = inject(AuthNavigationService);

  private readonly eventsSubject = new Subject<RaidRealtimeEvent>();
  private readonly resyncSubject = new Subject<void>();

  /** Eventos del dominio (raid_created, raid_attendance_changed, raid_deleted). */
  readonly events: Observable<RaidRealtimeEvent> = this.eventsSubject.asObservable();
  /** (Re)conexión establecida tras la apertura inicial: re-sincronizar listas. */
  readonly resync: Observable<void> = this.resyncSubject.asObservable();

  /** Estado de la conexión al stream (los errores de red los reintenta EventSource;
   * los errores HTTP, el backoff del servicio). */
  readonly isConnected = signal(false);
  /** True cuando la conexión cayó después de haber estado activa al menos una vez
   * (lo consume el header para mostrar el indicador; evita el parpadeo en la carga
   * inicial, change harden-sse-event-handling, design D2). */
  readonly isOffline = computed(() => this.hasConnected() && !this.isConnected());

  private source: EventSource | null = null;
  /** Al menos una apertura exitosa del stream (la primera no es una reconexión). */
  private readonly hasConnected = signal(false);
  private pendingNewRaids = 0;
  private batchTimer: ReturnType<typeof setTimeout> | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private reconnectDelayMs = RaidRealtimeService.RECONNECT_DELAY_INITIAL_MS;
  /** Evita que una sonda o reintento pendiente actúe después de destruir el servicio. */
  private destroyed = false;
  /** Sonda de sesión en curso: varios `onerror` seguidos no lanzan fetches duplicados. */
  private probing = false;

  constructor() {
    // La política de ruta se aplica desde el arranque (un visitante puede aterrizar
    // directo en la vista pública) y se reaplica en cada navegación: al entrar en
    // la vista pública se cierra el stream y al salir se reabre. El arranque usa
    // el `pathname` real del navegador: `router.url` aún es `/` porque la
    // navegación inicial no se ha resuelto cuando `AppComponent` crea este
    // servicio, así que la vista pública se detectaría solo tras el primer
    // `NavigationEnd`, con un EventSource y una sonda de sesión de más.
    this.applyRoutePolicy(this.platformLocation.pathname);
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe(() => this.applyRoutePolicy(this.router.url));
  }

  /**
   * Abre o cierra el stream según la ruta actual (change
   * add-public-raid-share-view): en el detalle público no hay sesión que sondear,
   * así que no se conecta.
   */
  private applyRoutePolicy(url: string): void {
    if (isPublicRaidPath(url)) {
      this.disconnect();
      return;
    }
    this.connect();
  }

  /** Cierra el stream y cancela cualquier reintento pendiente. */
  private disconnect(): void {
    this.clearReconnectTimer();
    this.source?.close();
    this.source = null;
    this.isConnected.set(false);
  }

  /**
   * Abre (o reabre) la conexión al stream SSE. Idempotente: si ya hay una conexión
   * viva (abierta o reconectando), no crea otra.
   */
  connect(): void {
    if (this.source !== null && this.source.readyState !== EventSource.CLOSED) {
      return;
    }
    this.clearReconnectTimer();
    this.source?.close();
    this.source = new EventSource(`${environment.backendUrl}/api/v1/raids/stream`, {
      withCredentials: true,
    });
    this.source.onopen = () => {
      // (Re)conexión exitosa: el backoff vuelve a su valor inicial y no hay reintento pendiente.
      this.reconnectDelayMs = RaidRealtimeService.RECONNECT_DELAY_INITIAL_MS;
      this.clearReconnectTimer();
      this.isConnected.set(true);
      if (this.hasConnected()) {
        // Reconexión tras una caída: pueden faltar eventos ocurridos offline.
        this.resyncSubject.next();
      }
      this.hasConnected.set(true);
    };
    this.source.onerror = () => {
      this.isConnected.set(false);
      // Un error HTTP cierra el EventSource sin reintento automático (readyState
      // CLOSED): se sonda la sesión con un fetch único. El 401 (sesión caducada)
      // cierra y redirige al login; el resto conserva el backoff acotado (design D2
      // del change harden-frontend-open-findings). Un error de red deja la conexión
      // en CONNECTING y el propio EventSource reintenta, así que no se interviene
      // para evitar dobles reintentos.
      if (this.source?.readyState === EventSource.CLOSED) {
        this.probeSession();
      }
    };
    this.listen<Raid>('raid_created', (data) => ({ type: 'raid_created', data }));
    this.listen<{ raidId: string; confirmedCount: number }>('raid_attendance_changed', (data) => ({
      type: 'raid_attendance_changed',
      data,
    }));
    this.listen<{ raidId: string }>('raid_deleted', (data) => ({ type: 'raid_deleted', data }));
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    if (this.batchTimer !== null) {
      clearTimeout(this.batchTimer);
      this.batchTimer = null;
    }
    this.clearReconnectTimer();
    this.source?.close();
    this.source = null;
    this.eventsSubject.complete();
    this.resyncSubject.complete();
  }

  /**
   * Sonda única de sesión cuando el stream cierra por error HTTP: `EventSource` no
   * expone el código de estado, así que se lanza un `fetch` a la propia URL del
   * stream. Un 401 identifica sesión caducada o inexistente: se cierra la conexión
   * sin reintentar y se redirige al login (change harden-frontend-open-findings,
   * design D2). Cualquier otro resultado (200, otro estado, error de red o timeout)
   * conserva la reconexión con backoff acotado.
   */
  private probeSession(): void {
    if (this.probing) {
      return;
    }
    this.probing = true;
    const controller = new AbortController();
    const timeoutId = setTimeout(
      () => controller.abort(),
      RaidRealtimeService.SESSION_PROBE_TIMEOUT_MS,
    );
    fetch(`${environment.backendUrl}/api/v1/raids/stream`, {
      credentials: 'include',
      signal: controller.signal,
    })
      .then((response) => {
        if (this.destroyed) {
          return;
        }
        if (response.status === 401) {
          this.source?.close();
          this.source = null;
          this.clearReconnectTimer();
          this.authNavigation.goToLogin();
          return;
        }
        // Sesión válida (u otro error no bloqueante): se descarta la respuesta del
        // stream y se conserva la reconexión con backoff.
        void response.body?.cancel();
        this.scheduleReconnect();
      })
      .catch(() => {
        // Sonda fallida (red o timeout): mantener el comportamiento de reconexión.
        this.scheduleReconnect();
      })
      .finally(() => {
        this.probing = false;
        clearTimeout(timeoutId);
      });
  }

  /** Programa un reintento con backoff exponencial (2 s → ×2 → tope 30 s). */
  private scheduleReconnect(): void {
    if (this.destroyed || this.reconnectTimer !== null) {
      return;
    }
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      this.reconnectDelayMs = Math.min(
        this.reconnectDelayMs * 2,
        RaidRealtimeService.RECONNECT_DELAY_MAX_MS,
      );
      this.connect();
    }, this.reconnectDelayMs);
  }

  private clearReconnectTimer(): void {
    if (this.reconnectTimer !== null) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
  }

  private listen<T>(name: string, wrap: (data: T) => RaidRealtimeEvent): void {
    this.source?.addEventListener(name, (event: Event) => {
      let payload: T;
      try {
        payload = JSON.parse((event as MessageEvent).data as string) as T;
      } catch (error) {
        // Evento malformado: se omite con un aviso; el stream y los demás
        // eventos siguen su curso (change harden-sse-event-handling, design D1).
        console.warn(`Evento SSE malformado '${name}': se omite`, error);
        return;
      }
      const realtimeEvent = wrap(payload);
      this.eventsSubject.next(realtimeEvent);
      if (realtimeEvent.type === 'raid_created') {
        this.scheduleNewRaidNotification();
      }
    });
  }

  /**
   * Agrupa las raid nuevas de una ráfaga corta en una sola notificación con la
   * cantidad. No notifica si el usuario ya está en la pantalla `/raids` (la
   * lista se actualiza sola).
   */
  private scheduleNewRaidNotification(): void {
    if (this.isOnRaidsPage()) {
      return;
    }
    this.pendingNewRaids++;
    if (this.batchTimer !== null) {
      clearTimeout(this.batchTimer);
    }
    this.batchTimer = setTimeout(() => {
      this.batchTimer = null;
      const count = this.pendingNewRaids;
      this.pendingNewRaids = 0;
      if (count > 0 && !this.isOnRaidsPage()) {
        this.snackBar
          .open(
            count === 1 ? '1 raid nueva convocada' : `${count} raids nuevas convocadas`,
            'Ver',
            { duration: 8000 },
          )
          .onAction()
          .pipe(takeUntilDestroyed(this.destroyRef))
          .subscribe(() => this.router.navigate(['/raids']));
      }
    }, RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS);
  }

  private isOnRaidsPage(): boolean {
    return this.router.url.startsWith('/raids');
  }
}
