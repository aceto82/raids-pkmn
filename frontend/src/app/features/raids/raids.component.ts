import {
  ChangeDetectionStrategy,
  Component,
  OnDestroy,
  OnInit,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { Subscription, fromEvent } from 'rxjs';
import { httpResource } from '@angular/common/http';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';

import type { Raid, RaidPage, RaidRealtimeEvent } from '@features/raids/models/raid';
import { RaidsService } from '@features/raids/raids.service';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';
import { RaidListStore } from '@features/raids/raid-list.store';
import { RaidMapModalComponent, RaidMapModalData } from './raid-map-modal.component';
import { RaidCardComponent } from './raid-card/raid-card.component';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';
import { PagerComponent } from '@shared/ui/pager/pager.component';

/**
 * Refresco ligero de la lista: las raids caducan solas a los 20 minutos de su
 * hora y la expiración no genera evento SSE (change add-raid-persistence-and-realtime).
 */
const REFRESH_INTERVAL_MS = 60_000;

/**
 * Tamaño de página del listado de raids en servidor (consistente con el de
 * gimnasios; change unify-naming-and-harden-raids).
 */
const PAGE_SIZE = 8;

/**
 * Pantalla de raids convocadas (change add-raid-persistence-and-realtime):
 * lista las raids activas en tarjetas que combinan el diseño de las tarjetas de
 * Pokémon (sprite, tipos, badges) y el de los gimnasios (nombre y dirección),
 * con confirmación de asistencia por usuario y modal de mapa al hacer clic.
 *
 * Se mantiene al día en tiempo real con el stream SSE: raids nuevas, cambios de
 * conteo y borrados se reflejan sin recargar; al resincronizar la conexión se
 * vuelve a consultar la lista para no perder eventos caídos.
 *
 * La colección vive en `RaidListStore` (change introduce-raid-list-store): el
 * recurso solo aporta el fetch y las mutaciones (eventos SSE y actualizaciones
 * optimistas) son operaciones de entidad del store (design D1-D5).
 */
@Component({
  selector: 'app-raids',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    PagerComponent,
    RaidCardComponent,
    ListStateComponent,
    MatFormFieldModule,
    MatSelectModule,
  ],
  templateUrl: './raids.component.html',
  styleUrl: './raids.component.scss',
})
export class RaidsComponent implements OnInit, OnDestroy {
  private readonly raidsService = inject(RaidsService);
  private readonly realtime = inject(RaidRealtimeService);
  private readonly raidListStore = inject(RaidListStore);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  /**
   * Fuente de verdad del render (decisión D4 de migrate-async-state-to-resource):
   * la colección la posee el store y el recurso solo aporta el fetch. Se alinea
   * con el patrón de alias de señales de `GymsComponent`.
   */
  readonly raids = this.raidListStore.entities;
  /** Página visible del listado paginado en servidor (0-based). */
  readonly page = signal(0);
  /** Ciudad activa en el filtro; cadena vacía = sin filtro. */
  readonly city = signal('');
  readonly totalPages = signal(0);

  /** Ciudades del catálogo para el selector de filtro (change add-city-catalog-and-filters). */
  private readonly citiesResource = httpResource<string[]>(() =>
    this.raidsService.listCitiesRequest(),
  );

  // En error, `value()` lanzaría: se devuelve vacío y `citiesError` avisa.
  readonly cities = computed<string[]>(() =>
    this.citiesResource.status() === 'error' ? [] : (this.citiesResource.value() ?? []),
  );

  readonly citiesError = computed(() => this.citiesResource.status() === 'error');

  /**
   * Petición del listado paginado: se rehace solo cuando cambian página o ciudad y se
   * puede relanzar con `reload()` (resync del stream SSE y refresco ligero por
   * temporizador). Al recargar, `raid_created` reaplica el filtro activo.
   */
  private readonly listResource = httpResource<RaidPage>(() =>
    this.raidsService.listRaidsRequest(this.page(), PAGE_SIZE, this.city() || undefined),
  );

  readonly loading = computed(
    () => this.listResource.isLoading() && this.raidListStore.entities().length === 0,
  );

  readonly error = computed(() => this.listResource.status() === 'error');

  private readonly subscriptions = new Subscription();
  private refreshTimer: ReturnType<typeof setInterval> | null = null;
  /** Raids con una petición de confirmación en vuelo (evita dobles toggles). */
  private readonly pendingToggles = new Set<string>();

  constructor() {
    // El recurso solo aporta el fetch: la colección del store manda en el template.
    effect(() => {
      if (!this.listResource.hasValue()) {
        return;
      }
      const paginated = this.listResource.value();
      this.raidListStore.setCollection(paginated.content);
      this.totalPages.set(paginated.totalPages);
    });
  }

  ngOnInit(): void {
    // El store es root: se vacía al montar para que la pantalla arranque con
    // estado de carga como antes (design D3).
    this.raidListStore.reset();
    this.subscriptions.add(this.realtime.events.subscribe((event) => this.onRealtimeEvent(event)));
    this.subscriptions.add(this.realtime.resync.subscribe(() => this.reload()));
    // Refresco ligero: la expiración de las raids no genera eventos SSE.
    this.startRefreshTimer();
    // El sondeo se pausa con la pestaña oculta y se resincroniza al volver
    // (change harden-frontend-open-findings, design D1).
    this.subscriptions.add(
      fromEvent(document, 'visibilitychange').subscribe(() => this.onVisibilityChange()),
    );
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
    if (this.refreshTimer !== null) {
      clearInterval(this.refreshTimer);
      this.refreshTimer = null;
    }
  }

  /** (Re)consulta la página visible de raids activas. */
  reload(): void {
    this.listResource.reload();
  }

  /** Arranca el sondeo de respaldo si no hay uno pendiente. */
  private startRefreshTimer(): void {
    if (this.refreshTimer === null) {
      this.refreshTimer = setInterval(() => this.reload(), REFRESH_INTERVAL_MS);
    }
  }

  /**
   * Pausa el sondeo con la pestaña oculta (no se consume backend en segundo
   * plano) y, al volver, resincroniza la lista con el servidor antes de reanudar.
   * La resincronización sustituye la colección entera, así que no duplica
   * entradas ya recibidas por el stream SSE.
   */
  private onVisibilityChange(): void {
    if (document.hidden) {
      if (this.refreshTimer !== null) {
        clearInterval(this.refreshTimer);
        this.refreshTimer = null;
      }
      return;
    }
    this.reload();
    this.startRefreshTimer();
  }

  /**
   * Filtra por ciudad: resetea a la página 0 y consulta al instante con el filtro
   * activo (requisito "Cambio de ciudad reinicia la paginación").
   */
  onCityChange(city: string): void {
    this.city.set(city);
    this.page.set(0);
  }

  /** Navega a otra página (restringida al rango válido) y recarga. */
  gotoPage(target: number): void {
    const next = Math.max(0, Math.min(target, this.totalPages() - 1));
    if (next === this.page()) {
      return;
    }
    this.page.set(next);
  }

  /** Aplica los eventos del stream SSE sobre la lista sin recargar. */
  private onRealtimeEvent(event: RaidRealtimeEvent): void {
    switch (event.type) {
      case 'raid_created': {
        // Con paginación en servidor la raid nueva puede caer en cualquier
        // página: se recarga la página visible en vez de insertarla a mano.
        this.reload();
        break;
      }
      case 'raid_attendance_changed': {
        const { raidId, confirmedCount } = event.data;
        this.raidListStore.applyAttendance(raidId, confirmedCount);
        break;
      }
      case 'raid_deleted': {
        const { raidId } = event.data;
        this.raidListStore.removeRaid(raidId);
        break;
      }
    }
  }

  /**
   * Confirma o quita la asistencia con actualización optimista; si el servidor
   * falla, revierte el cambio y avisa. El clic no debe abrir el modal de mapa.
   */
  toggleConfirm(raid: Raid, event: Event): void {
    event.stopPropagation();
    if (this.pendingToggles.has(raid.id)) {
      return;
    }
    this.pendingToggles.add(raid.id);

    // Snapshot de la entidad actual para el rollback (design D4).
    const previous = this.raidListStore.entities().find((item) => item.id === raid.id) ?? raid;
    const wasConfirmed = previous.confirmedByMe;
    this.raidListStore.updateConfirmation(
      raid.id,
      !wasConfirmed,
      previous.confirmedCount + (wasConfirmed ? -1 : 1),
    );

    const request = wasConfirmed
      ? this.raidsService.unconfirmAttendance(raid.id)
      : this.raidsService.confirmAttendance(raid.id);

    request.subscribe({
      next: (updated) => {
        this.raidListStore.upsertRaid(updated);
      },
      error: () => {
        this.raidListStore.upsertRaid(previous);
        this.snackBar.open('No se pudo actualizar la confirmación', 'Cerrar', { duration: 4000 });
      },
      complete: () => this.pendingToggles.delete(raid.id),
    });
  }

  /**
   * Elimina la raid (el control solo se muestra al creador, vía `canDelete`)
   * con actualización optimista; si el servidor falla, restaura la lista y
   * avisa. El clic no debe abrir el modal de mapa.
   */
  deleteRaid(raid: Raid, event: Event): void {
    event.stopPropagation();
    // Snapshot de la lista completa: la restauración devuelve el orden original
    // (design D5; re-insertar la entidad sola con upsert la dejaría al final).
    const previous = this.raidListStore.entities();
    this.raidListStore.removeRaid(raid.id);
    this.raidsService.deleteRaid(raid.id).subscribe({
      next: () => this.snackBar.open('Raid eliminada', 'Cerrar', { duration: 4000 }),
      error: () => {
        this.raidListStore.setCollection(previous);
        this.snackBar.open('No se pudo eliminar la raid', 'Cerrar', { duration: 4000 });
      },
    });
  }

  /** Abre el modal con el mapa del gimnasio de la raid. */
  openMap(raid: Raid): void {
    // Payload tipado con el contrato del modal: si la forma cambia, el error
    // de compilación aparece aquí y no en runtime dentro del diálogo.
    const data: RaidMapModalData = { raid };
    this.dialog.open(RaidMapModalComponent, {
      data,
      width: '560px',
      maxWidth: '95vw',
    });
  }
}
