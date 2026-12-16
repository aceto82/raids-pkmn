import { Injectable, OnDestroy, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Subject } from 'rxjs';

import { environment } from '../../environments/environment';
import { Raid, RaidRealtimeEvent } from '../models/raid';

/**
 * Conexión en tiempo real al stream SSE de raids
 * (change add-raid-persistence-and-realtime).
 *
 * Singleton de root: abre el `EventSource` al crearse (la sesión vive en el
 * backend, por lo que la app siempre está autenticada). Expone:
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

  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  /** Eventos del dominio (raid_created, raid_attendance_changed, raid_deleted). */
  readonly events = new Subject<RaidRealtimeEvent>();
  /** (Re)conexión establecida tras la apertura inicial: re-sincronizar listas. */
  readonly resync = new Subject<void>();

  /** Estado de la conexión al stream (la reconexión la gestiona EventSource). */
  readonly isConnected = signal(false);

  private source: EventSource | null = null;
  private openedOnce = false;
  private pendingNewRaids = 0;
  private batchTimer: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    this.connect();
  }

  /** Abre (o reabre) la conexión al stream SSE. */
  connect(): void {
    this.source = new EventSource(`${environment.backendUrl}/api/v1/raids/stream`, {
      withCredentials: true,
    });
    this.source.onopen = () => {
      this.isConnected.set(true);
      if (this.openedOnce) {
        // Reconexión tras una caída: pueden faltar eventos ocurridos offline.
        this.resync.next();
      }
      this.openedOnce = true;
    };
    this.source.onerror = () => this.isConnected.set(false);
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
    this.source?.close();
    this.source = null;
    this.events.complete();
    this.resync.complete();
  }

  private listen<T>(name: string, wrap: (data: T) => RaidRealtimeEvent): void {
    this.source?.addEventListener(name, (event: Event) => {
      const payload = JSON.parse((event as MessageEvent).data as string) as T;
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
          .subscribe(() => this.router.navigate(['/raids']));
      }
    }, RaidRealtimeService.NOTIFICATION_BATCH_WINDOW_MS);
  }

  private isOnRaidsPage(): boolean {
    return this.router.url.startsWith('/raids');
  }
}