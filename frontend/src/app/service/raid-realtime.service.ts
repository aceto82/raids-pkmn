import { DestroyRef, Injectable, OnDestroy, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Subject } from 'rxjs';

import { environment } from '../../environments/environment';
import type { Raid, RaidRealtimeEvent } from '../models/raid';

/**
 * Conexión en tiempo real al stream SSE de raids
 * (change add-raid-persistence-and-realtime).
 *
 * Singleton de root: abre el `EventSource` al crearse y, si la conexión muere por un
 * error HTTP (p. ej. sesión caducada), la restablece con backoff acotado (change
 * fix-auth-interceptor-401-and-sse-reconnect). Expone:
 *
 * - `events`: los eventos del dominio para que la pantalla `/raids` actualice
 *   su lista sin recargar.
 * - `resync`: se emite al reconectar después de la apertura inicial, para que
 *   los consumidores re-sincronicen la lista y no pierdan eventos caídos.
 * - Notificación agrupada: cuando llega una raid nueva y el usuario está en
 *   otra pantalla, muestra un único snackbar indicando la cantidad tras una
 *   ventana de ráfaga de ~3 s.
 */
@Injectable({ providedIn: 'root' })
export class RaidRealtimeService implements OnDestroy {
  /** Ventana de ráfaga para agrupar notificaciones de raids nuevas (ms). */
  static readonly NOTIFICATION_BATCH_WINDOW_MS = 3000;
  /** Retardo inicial del backoff de reconexión del stream SSE (ms). */
  static readonly RECONNECT_DELAY_INITIAL_MS = 2000;
  /** Tope del backoff de reconexión del stream SSE (ms). */
  static readonly RECONNECT_DELAY_MAX_MS = 30000;

  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  /** Eventos del dominio (raid_created, raid_attendance_changed, raid_deleted). */
  readonly events = new Subject<RaidRealtimeEvent>();
  /** (Re)conexión establecida tras la apertura inicial: re-sincronizar listas. */
  readonly resync = new Subject<void>();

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

  constructor() {
    this.connect();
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
        this.resync.next();
      }
      this.hasConnected.set(true);
    };
    this.source.onerror = () => {
      this.isConnected.set(false);
      // Un error HTTP (p. ej. 401 por sesión caducada) cierra el EventSource sin
      // reintento automático: se reintenta con backoff acotado (design D3). Un error
      // de red deja la conexión en CONNECTING y el propio EventSource reintenta, así
      // que no se interviene para evitar dobles reintentos.
      if (this.source?.readyState === EventSource.CLOSED) {
        this.scheduleReconnect();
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
    if (this.batchTimer !== null) {
      clearTimeout(this.batchTimer);
      this.batchTimer = null;
    }
    this.clearReconnectTimer();
    this.source?.close();
    this.source = null;
    this.events.complete();
    this.resync.complete();
  }

  /** Programa un reintento con backoff exponencial (2 s → ×2 → tope 30 s). */
  private scheduleReconnect(): void {
    if (this.reconnectTimer !== null) {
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
      this.events.next(realtimeEvent);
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
