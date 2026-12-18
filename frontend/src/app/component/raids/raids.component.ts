import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { Subscription } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatRippleModule } from '@angular/material/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';

import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
  typeTextColor as textColorFor,
  typeIconUrl,
} from '../../models/pokemon-type-colors';
import { Raid, RaidRealtimeEvent } from '../../models/raid';
import { RaidsService } from '../../service/raids.service';
import { RaidRealtimeService } from '../../service/raid-realtime.service';
import { RaidMapModalComponent } from './raid-map-modal.component';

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
 */
@Component({
  selector: 'app-raids',
  standalone: true,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatRippleModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
  ],
  template: `
    <div class="raids-page">
      <header class="page-header">
        <h1>Raids convocadas</h1>
        <p class="page-subtitle">
          Raids activas. Cada raid se desactiva 20 minutos después de su hora.
        </p>
      </header>

      @if (loading()) {
        <div class="state">
          <mat-spinner diameter="40" class="spinner"></mat-spinner>
        </div>
      } @else if (error()) {
        <div class="state error">
          <mat-icon class="state-icon" aria-hidden="true">cloud_off</mat-icon>
          <p>No se pudo cargar la lista de raids.</p>
        </div>
      } @else if (raids().length === 0) {
        <div class="state empty">
          <mat-icon class="state-icon" aria-hidden="true">emoji_events</mat-icon>
          <p>No hay raids convocadas por ahora.</p>
          <p class="state-hint">Crea la primera desde un gimnasio.</p>
        </div>
      } @else {
        <div class="raid-grid">
          @for (raid of raids(); track raid.id) {
            <mat-card
              class="raid-card"
              matRipple
              tabindex="0"
              (click)="openMap(raid)"
              (keydown.enter)="openMap(raid)"
              [style.--rp-boss-tint]="firstTypeColor(raid)"
              [attr.aria-label]="'Raid de ' + raid.bossName + ' en ' + raid.gym.name"
            >
              <div class="raid-boss">
                <div class="raid-boss-info">
                  <div class="raid-boss-title">
                    <h2 class="raid-boss-name">{{ raid.bossName }}</h2>
                    @if (raid.bossShiny) {
                      <span class="badge badge-shiny">✨ Shiny</span>
                    }
                    @if (raid.bossDark) {
                      <span class="badge">Oscuro</span>
                    }
                    @if (raid.weatherBoosted) {
                      <span class="badge badge-weather">
                        <img
                          class="badge-icon"
                          src="assets/weather-boost.svg"
                          alt=""
                          aria-hidden="true"
                        />
                        Potenciado por el clima
                      </span>
                    }
                  </div>
                  <div class="raid-types">
                    @for (type of raid.bossTypes; track type) {
                      <span
                        class="type-pill"
                        [style.background]="typeColor(type)"
                        [style.color]="typeTextColor(type)"
                      >
                        <span class="type-pill-icon">
                          <img [src]="typeIcon(type)" alt="" />
                        </span>
                        <span class="type-pill-label">{{ typeLabel(type) }}</span>
                      </span>
                    }
                  </div>
                  <div class="raid-boss-meta">
                    <span class="chip">{{ raid.level?.description ?? 'Nivel' }}</span>
                    <span class="chip">Ronda {{ raid.round }}</span>
                  </div>
                </div>
                <div class="raid-sprite-panel" [style.background]="panelColor(raid)">
                  @if (spriteUrl(raid); as src) {
                    <img class="raid-sprite" [src]="src" [alt]="raid.bossName" loading="lazy" />
                  } @else {
                    <mat-icon class="raid-sprite-fallback" aria-hidden="true"
                      >pest_control</mat-icon
                    >
                  }
                </div>
              </div>

              <div class="raid-gym">
                <mat-icon class="gym-icon" aria-hidden="true">place</mat-icon>
                <div class="raid-gym-text">
                  <span class="raid-gym-name">{{ raid.gym.name }}</span>
                  <span class="raid-gym-address">{{ raid.gym.address }}</span>
                </div>
              </div>

              <div class="raid-footer">
                <div class="raid-meta">
                  <span class="meta-item">
                    <mat-icon class="meta-icon" aria-hidden="true">schedule</mat-icon>
                    {{ formatTime(raid.raidTime) }}
                  </span>
                  <span class="meta-item raid-count">
                    <mat-icon class="meta-icon" aria-hidden="true">group</mat-icon>
                    {{ raid.confirmedCount }} confirmados
                  </span>
                </div>
                <div class="raid-footer-actions">
                  @if (raid.canDelete) {
                    <button
                      mat-icon-button
                      type="button"
                      class="delete-button"
                      matTooltip="Eliminar raid"
                      aria-label="Eliminar raid"
                      (click)="deleteRaid(raid, $event)"
                    >
                      <mat-icon>delete</mat-icon>
                    </button>
                  }
                  <button
                    mat-stroked-button
                    type="button"
                    class="confirm-button"
                    [class.confirmed]="raid.confirmedByMe"
                    (click)="toggleConfirm(raid, $event)"
                    [attr.aria-pressed]="raid.confirmedByMe"
                  >
                    <mat-icon>{{ raid.confirmedByMe ? 'remove_circle' : 'add_circle' }}</mat-icon>
                    {{ raid.confirmedByMe ? 'Quitar confirmación' : 'Confirmar asistencia' }}
                  </button>
                </div>
              </div>
            </mat-card>
          }
        </div>
        <!-- Paginador en servidor al estilo del listado de gimnasios:
             ventana de números, raya separadora, total y chevron prev/next
             (change unify-naming-and-harden-raids). -->
        @if (totalPages() > 1) {
          <nav class="pager" aria-label="Paginación de raids">
            <button
              class="pager-chevron"
              (click)="gotoPage(page() - 1)"
              [disabled]="page() === 0"
              aria-label="Página anterior"
            >
              <mat-icon>chevron_left</mat-icon>
            </button>
            @if (hasLeadingGap()) {
              <span class="pager-dash" aria-hidden="true"></span>
            }
            @for (p of pageWindow(); track p) {
              <button class="pager-number" [class.active]="p === page()" (click)="gotoPage(p)">
                {{ p + 1 }}
              </button>
            }
            @if (hasTrailingGap()) {
              <span class="pager-dash" aria-hidden="true"></span>
              <button class="pager-number" (click)="gotoPage(totalPages() - 1)">
                {{ totalPages() }}
              </button>
            }
            <button
              class="pager-chevron"
              (click)="gotoPage(page() + 1)"
              [disabled]="page() === totalPages() - 1"
              aria-label="Página siguiente"
            >
              <mat-icon>chevron_right</mat-icon>
            </button>
          </nav>
        }
      }
    </div>
  `,
  styles: [
    `
      .raids-page {
        max-width: var(--rp-page-max-width);
        margin: 0 auto;
        padding: var(--rp-page-padding);
      }
      .page-header {
        margin-bottom: 20px;
      }
      .page-header h1 {
        margin: 0 0 4px;
        font-size: 1.75rem;
        font-weight: 700;
        letter-spacing: 0.2px;
      }
      .page-subtitle {
        margin: 0;
        opacity: 0.75;
        font-size: 0.95rem;
      }

      .state {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 8px;
        padding: 48px 16px;
        text-align: center;
        opacity: 0.85;
      }
      .state p {
        margin: 0;
      }
      .state-icon {
        font-size: 48px;
        width: 48px;
        height: 48px;
        opacity: 0.5;
      }
      .state-hint {
        font-size: 0.85rem;
        opacity: 0.7;
      }

      /* Cuadrícula responsiva: una columna en pantallas estrechas, varias en
       anchas (mismo patrón que la lista de gimnasios). */
      .raid-grid {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
        gap: 16px;
      }

      /* Tarjeta: tinte del primer tipo del jefe (como la card del formulario)
       sobre la superficie del tema, con la estructura Pokémon (jefe) + gimnasio. */
      .raid-card {
        display: flex;
        flex-direction: column;
        gap: 12px;
        padding: 16px;
        cursor: pointer;
        background:
          linear-gradient(
            color-mix(in srgb, var(--rp-boss-tint, transparent) 14%, transparent),
            color-mix(in srgb, var(--rp-boss-tint, transparent) 14%, transparent)
          ),
          var(--rp-surface);
        border: 1px solid var(--rp-outline);
        border-radius: var(--rp-radius-lg);
        box-shadow: var(--rp-elevation-1);
      }
      .raid-card:focus-visible {
        outline: 2px solid var(--rp-accent);
        outline-offset: 2px;
      }

      .raid-boss {
        display: flex;
        align-items: center;
        gap: 12px;
      }
      .raid-boss-info {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        gap: 8px;
      }
      .raid-boss-title {
        display: flex;
        align-items: center;
        gap: 8px;
        flex-wrap: wrap;
      }
      .raid-boss-name {
        margin: 0;
        font-size: 1.3rem;
        font-weight: 800;
        line-height: 1.1;
      }
      .badge {
        font-size: 0.7rem;
        font-weight: 600;
        padding: 2px 8px;
        border-radius: var(--rp-radius-pill);
        background: var(--rp-surface-strong);
        white-space: nowrap;
      }
      .badge-weather {
        display: inline-flex;
        align-items: center;
        gap: 5px;
      }
      .badge-icon {
        width: 14px;
        height: 14px;
        display: block;
      }
      .raid-types {
        display: flex;
        flex-wrap: wrap;
        gap: 6px;
      }
      .type-pill {
        display: inline-flex;
        align-items: center;
        gap: 5px;
        padding: 3px 10px 3px 3px;
        border-radius: var(--rp-radius-pill);
        font-weight: 600;
        font-size: 0.78rem;
      }
      .type-pill-icon {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        width: 20px;
        height: 20px;
        border-radius: 50%;
        background: #ffffff;
      }
      .type-pill-icon img {
        width: 14px;
        height: 14px;
      }
      .raid-boss-meta {
        display: flex;
        gap: 6px;
        flex-wrap: wrap;
      }
      .chip {
        font-size: 0.78rem;
        font-weight: 600;
        padding: 2px 10px;
        border-radius: var(--rp-radius-pill);
        background: var(--rp-surface-strong);
      }

      /* Panel del sprite al estilo de la card del jefe del formulario. */
      .raid-sprite-panel {
        position: relative;
        flex: 0 0 96px;
        height: 96px;
        border-radius: var(--rp-radius-md);
        display: flex;
        align-items: center;
        justify-content: center;
        overflow: hidden;
      }
      .raid-sprite {
        width: 80px;
        height: 80px;
        object-fit: contain;
      }
      .raid-sprite-fallback {
        font-size: 32px;
        width: 32px;
        height: 32px;
        opacity: 0.6;
      }

      .raid-gym {
        display: flex;
        gap: 8px;
        align-items: flex-start;
      }
      .gym-icon {
        color: var(--rp-accent);
        flex-shrink: 0;
      }
      .raid-gym-text {
        display: flex;
        flex-direction: column;
        min-width: 0;
      }
      .raid-gym-name {
        font-weight: 700;
        font-size: 0.95rem;
      }
      .raid-gym-address {
        font-size: 0.83rem;
        opacity: 0.75;
      }

      .raid-footer {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 8px;
        border-top: 1px solid var(--rp-outline);
        padding-top: 12px;
        flex-wrap: wrap;
      }
      .raid-meta {
        display: flex;
        gap: 12px;
        flex-wrap: wrap;
      }
      .meta-item {
        display: inline-flex;
        align-items: center;
        gap: 4px;
        font-size: 0.85rem;
        opacity: 0.85;
      }
      .meta-icon {
        font-size: 18px;
        width: 18px;
        height: 18px;
      }
      .confirm-button {
        border-radius: var(--rp-radius-pill);
        white-space: nowrap;
      }
      .confirm-button.confirmed {
        border-color: var(--rp-accent);
        color: var(--rp-accent);
      }
      .raid-footer-actions {
        display: flex;
        align-items: center;
        gap: 4px;
      }
      .delete-button {
        opacity: 0.7;
      }
      .delete-button:hover {
        opacity: 1;
        color: #e5484d;
      }

      /* Paginador Raycast: página activa como cuadrado relleno, inactivas
       en texto apagado, raya separadora y chevrons en los extremos. */
      .pager {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 8px;
        margin-top: 24px;
      }
      .pager-number {
        min-width: 32px;
        height: 32px;
        padding: 0 8px;
        border: none;
        border-radius: var(--rp-radius-sm);
        background: transparent;
        color: var(--rp-text-muted);
        font:
          500 14px 'Inter',
          'Roboto',
          sans-serif;
        cursor: pointer;
      }
      .pager-number:hover {
        color: var(--rp-text);
      }
      .pager-number.active {
        background: var(--rp-surface-strong);
        color: var(--rp-text);
      }
      .pager-dash {
        width: 40px;
        height: 2px;
        border-radius: 1px;
        background: var(--rp-outline);
      }
      .pager-chevron {
        display: flex;
        align-items: center;
        justify-content: center;
        border: none;
        background: transparent;
        color: var(--rp-text-muted);
        cursor: pointer;
      }
      .pager-chevron:hover:not(:disabled) {
        color: var(--rp-text);
      }
      .pager-chevron:disabled {
        opacity: 0.35;
        cursor: default;
      }
    `,
  ],
})
export class RaidsComponent implements OnInit, OnDestroy {
  private readonly raidsService = inject(RaidsService);
  private readonly realtime = inject(RaidRealtimeService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly sanitizer = inject(DomSanitizer);

  readonly raids = signal<Raid[]>([]);
  readonly loading = signal(true);
  readonly error = signal(false);
  /** Página visible del listado paginado en servidor (0-based). */
  readonly page = signal(0);
  readonly totalPages = signal(0);

  private readonly subscriptions = new Subscription();
  private refreshTimer: ReturnType<typeof setInterval> | null = null;
  /** Raids con una petición de confirmación en vuelo (evita dobles toggles). */
  private readonly pendingToggles = new Set<string>();

  ngOnInit(): void {
    this.load();
    this.subscriptions.add(this.realtime.events.subscribe((event) => this.onRealtimeEvent(event)));
    this.subscriptions.add(this.realtime.resync.subscribe(() => this.load()));
    // Refresco ligero: la expiración de las raids no genera eventos SSE.
    this.refreshTimer = setInterval(() => this.load(), REFRESH_INTERVAL_MS);
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
    if (this.refreshTimer !== null) {
      clearInterval(this.refreshTimer);
      this.refreshTimer = null;
    }
  }

  /** (Re)consulta la página visible de raids activas. */
  load(): void {
    this.error.set(false);
    this.raidsService.listRaids(this.page(), PAGE_SIZE).subscribe({
      next: (paginated) => {
        this.raids.set(paginated.content);
        this.totalPages.set(paginated.totalPages);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(true);
        this.loading.set(false);
      },
    });
  }

  /** Navega a otra página (restringida al rango válido) y recarga. */
  gotoPage(target: number): void {
    const next = Math.max(0, Math.min(target, this.totalPages() - 1));
    if (next === this.page()) {
      return;
    }
    this.page.set(next);
    this.load();
  }

  /** Ventana de hasta 5 números de página centrada en la actual. */
  readonly pageWindow = computed(() => {
    const total = this.totalPages();
    const start = Math.max(0, Math.min(this.page() - 2, total - 5));
    return Array.from({ length: Math.min(5, total) }, (_, i) => start + i);
  });

  /** Hay páginas ocultas antes de la ventana (raya separadora izquierda). */
  readonly hasLeadingGap = computed(() => this.pageWindow().length > 0 && this.pageWindow()[0] > 0);

  /** Hay páginas ocultas después de la ventana (raya + total). */
  readonly hasTrailingGap = computed(() => {
    const window = this.pageWindow();
    return window.length > 0 && window[window.length - 1] < this.totalPages() - 1;
  });

  /** Aplica los eventos del stream SSE sobre la lista sin recargar. */
  private onRealtimeEvent(event: RaidRealtimeEvent): void {
    switch (event.type) {
      case 'raid_created': {
        // Con paginación en servidor la raid nueva puede caer en cualquier
        // página: se recarga la página visible en vez de insertarla a mano.
        this.load();
        break;
      }
      case 'raid_attendance_changed': {
        const { raidId, confirmedCount } = event.data;
        this.raids.update((list) =>
          list.map((raid) => (raid.id === raidId ? { ...raid, confirmedCount } : raid)),
        );
        break;
      }
      case 'raid_deleted': {
        const { raidId } = event.data;
        this.raids.update((list) => list.filter((raid) => raid.id !== raidId));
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

    const wasConfirmed = raid.confirmedByMe;
    this.raids.update((list) =>
      list.map((item) =>
        item.id === raid.id
          ? {
              ...item,
              confirmedByMe: !wasConfirmed,
              confirmedCount: item.confirmedCount + (wasConfirmed ? -1 : 1),
            }
          : item,
      ),
    );

    const request = wasConfirmed
      ? this.raidsService.unconfirmAttendance(raid.id)
      : this.raidsService.confirmAttendance(raid.id);

    request.subscribe({
      next: (updated) => {
        this.raids.update((list) => list.map((item) => (item.id === raid.id ? updated : item)));
      },
      error: () => {
        this.raids.update((list) =>
          list.map((item) =>
            item.id === raid.id
              ? {
                  ...item,
                  confirmedByMe: wasConfirmed,
                  confirmedCount: item.confirmedCount + (wasConfirmed ? 1 : -1),
                }
              : item,
          ),
        );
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
    const previous = this.raids();
    this.raids.update((list) => list.filter((item) => item.id !== raid.id));
    this.raidsService.deleteRaid(raid.id).subscribe({
      next: () => this.snackBar.open('Raid eliminada', 'Cerrar', { duration: 4000 }),
      error: () => {
        this.raids.set(previous);
        this.snackBar.open('No se pudo eliminar la raid', 'Cerrar', { duration: 4000 });
      },
    });
  }

  /** Abre el modal con el mapa del gimnasio de la raid. */
  openMap(raid: Raid): void {
    this.dialog.open(RaidMapModalComponent, {
      data: raid,
      width: '560px',
      maxWidth: '95vw',
    });
  }

  firstType(raid: Raid): string {
    return raid.bossTypes[0] ?? '';
  }

  typeColor(type: string): string {
    return (POKEMON_TYPE_COLORS as Record<string, string>)[type] ?? '#919AA2';
  }

  firstTypeColor(raid: Raid): string {
    return this.typeColor(this.firstType(raid));
  }

  panelColor(raid: Raid): string {
    const type = this.firstType(raid);
    return type ? this.typeColor(type) : 'var(--rp-surface-strong)';
  }

  typeLabel(type: string): string {
    return (POKEMON_TYPE_LABELS as Record<string, string>)[type] ?? type;
  }

  typeTextColor(type: string): string {
    return textColorFor(this.typeColor(type));
  }

  typeIcon(type: string): string {
    return typeIconUrl(type);
  }

  /**
   * Sprite del jefe: ilustración oficial shiny si está marcado, normal en caso
   * contrario; null si no hay sprite (el template muestra el icono de fallback).
   * El tipo se infiere (SafeResourceUrl | null) porque la URL confiable de
   * Angular no es asignable a `string`.
   */
  spriteUrl(raid: Raid) {
    const url = raid.bossShiny ? raid.sprites?.front_shiny : raid.sprites?.front_default;
    return url ? this.sanitizer.bypassSecurityTrustResourceUrl(url) : null;
  }

  /** Hora en formato 12 horas (mismo formato que el texto generado). */
  formatTime(iso: string): string {
    const date = new Date(iso);
    let hours = date.getHours();
    const minutes = String(date.getMinutes()).padStart(2, '0');
    const suffix = hours >= 12 ? 'PM' : 'AM';
    hours = hours % 12 || 12;
    return `${hours}:${minutes} ${suffix}`;
  }
}
