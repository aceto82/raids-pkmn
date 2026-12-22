import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatRippleModule } from '@angular/material/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';

import { POKEMON_TYPE_COLORS } from '@shared/utils/pokemon-type-colors';
import { formatDistanceKm } from '@shared/utils/geo-distance';
import type { Raid } from '@features/raids/models/raid';
import { TypePillComponent } from '@shared/ui/type-pill/type-pill.component';
import { FormatService } from '@features/raid-form/format.service';
import { GYM_COLORS } from '@features/raid-form/models/raid-form';
import type { RaidFormData } from '@features/raid-form/models/raid-form';

/** Máximo de confirmados que representa la barra de progreso de la tarjeta. */
export const MAX_CONFIRMED = 20;

/**
 * Tarjeta de raid del listado (change extract-frontend-subcomponents): combina
 * el diseño de las tarjetas de Pokémon (jefe, sprite, tipos, badges) y el de
 * los gimnasios (nombre y dirección), con confirmación de asistencia y borrado.
 *
 * Componente presentacional: recibe la raid y reenvía las acciones al caller
 * (`openMap`, `delete`, `toggleConfirm` con el `$event` original para que este
 * haga `stopPropagation`). La hora se formatea con `DatePipe` (formato 12h
 * `h:mm a`, idéntico al método `formatTime` que reemplaza); el locale `es` no
 * está registrado en la app y CLDR renderizaría "p. m." en vez de "PM".
 * La copia del texto para redes se hace dentro de la tarjeta (como en
 * `gym-card`), con `stopPropagation()` para no abrir el modal de mapa.
 */
@Component({
  selector: 'app-raid-card',
  standalone: true,
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatRippleModule,
    MatTooltipModule,
    TypePillComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <mat-card
      class="raid-card"
      matRipple
      tabindex="0"
      (click)="openMap.emit(raid())"
      (keydown.enter)="openMap.emit(raid())"
      [style.--rp-boss-tint]="bossTint()"
      [attr.aria-label]="'Raid de ' + raid().bossName + ' en ' + raid().gym.name"
    >
      <div class="raid-boss">
        <div class="raid-boss-info">
          <div class="raid-boss-title">
            <h2 class="raid-boss-name">{{ raid().bossName }}</h2>
            @if (raid().bossShiny) {
              <span class="badge badge-shiny" matTooltip="Shiny" aria-label="Shiny">✨</span>
            }
            @if (raid().bossDark) {
              <span class="badge" matTooltip="Oscuro" aria-label="Oscuro">Osc</span>
            }
            @if (raid().weatherBoosted) {
              <span
                class="badge badge-weather"
                matTooltip="Potenciado por el clima"
                aria-label="Potenciado por el clima"
              >
                <img class="badge-icon" src="assets/weather-boost.svg" alt="" aria-hidden="true" />
              </span>
            }
          </div>
          <div class="raid-types">
            @for (type of raid().bossTypes; track type) {
              <app-type-pill [type]="type" />
            }
          </div>
          <div class="raid-boss-meta">
            <span class="chip">{{ raid().level?.description ?? 'Nivel' }}</span>
            <span class="chip">Ronda {{ raid().round }}</span>
          </div>
        </div>
        <div class="raid-sprite-panel" [style.background]="panelColor()">
          @if (spriteUrl(); as src) {
            <img class="raid-sprite" [src]="src" [alt]="raid().bossName" loading="lazy" />
          } @else {
            <mat-icon class="raid-sprite-fallback" aria-hidden="true">pest_control</mat-icon>
          }
        </div>
      </div>

      <div class="raid-gym">
        <span class="gym-icon-chip">
          <mat-icon class="gym-icon" [style.color]="gymColorHex()" aria-hidden="true"
            >place</mat-icon
          >
        </span>
        <div class="raid-gym-text">
          <span class="raid-gym-name">{{ raid().gym.name }}</span>
          <span class="raid-gym-address">{{ raid().gym.address }}</span>
        </div>
      </div>

      <div class="raid-footer">
        <div class="raid-progress-row">
          <div class="raid-progress-top">
            <mat-icon class="meta-icon" aria-hidden="true">group</mat-icon>
            <div
              class="progress-track"
              role="progressbar"
              aria-valuemin="0"
              [attr.aria-valuemax]="maxConfirmed"
              [attr.aria-valuenow]="raid().confirmedCount"
              [attr.aria-valuetext]="confirmedText()"
              [attr.aria-label]="confirmedText()"
            >
              <div class="progress-fill" [style.width.%]="progressPercent()"></div>
            </div>
            <button
              mat-icon-button
              type="button"
              class="confirm-button"
              [class.confirmed]="raid().confirmedByMe"
              [matTooltip]="raid().confirmedByMe ? 'Quitar confirmación' : 'Confirmar asistencia'"
              [attr.aria-label]="
                raid().confirmedByMe ? 'Quitar confirmación' : 'Confirmar asistencia'
              "
              [attr.aria-pressed]="raid().confirmedByMe"
              (click)="toggleConfirm.emit({ raid: raid(), event: $event })"
            >
              <mat-icon>{{ raid().confirmedByMe ? 'remove_circle' : 'add_circle' }}</mat-icon>
            </button>
          </div>
          <span class="progress-count">{{ confirmedShort() }}</span>
        </div>
        <div class="raid-footer-top">
          <span class="meta-item">
            <mat-icon class="meta-icon" aria-hidden="true">schedule</mat-icon>
            {{ raid().raidTime | date: 'h:mm a' }}
          </span>
          <!-- Distancia al punto del filtro de cercanía (change
               add-geolocation-distance-filter): solo existe cuando el filtro
               está activo; sin él la tarjeta mantiene su presentación actual.
               Reutiliza la clase meta-item existente para no crecer el budget
               de estilos del componente. -->
          @if (distanceLabel(); as distance) {
            <span class="meta-item meta-distance" matTooltip="Distancia a tu ubicación">
              <mat-icon class="meta-icon" aria-hidden="true">near_me</mat-icon>
              {{ distance }}
            </span>
          }
          <div class="raid-footer-actions">
            <button
              mat-icon-button
              type="button"
              class="copy-button"
              matTooltip="Copiar"
              aria-label="Copiar"
              (click)="copy(); $event.stopPropagation()"
            >
              <mat-icon>content_copy</mat-icon>
            </button>
            @if (raid().canDelete) {
              <button
                mat-icon-button
                type="button"
                class="delete-button"
                matTooltip="Eliminar raid"
                aria-label="Eliminar raid"
                (click)="delete.emit({ raid: raid(), event: $event })"
              >
                <mat-icon>delete</mat-icon>
              </button>
            }
          </div>
        </div>
      </div>
    </mat-card>
  `,
  styles: `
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
      align-items: stretch;
    }
    /* Chip del icono del gimnasio: fondo de botón normal, altura de las
       dos filas de texto (nombre + dirección); el glifo lleva el color
       del equipo. */
    .gym-icon-chip {
      display: flex;
      align-items: center;
      justify-content: center;
      flex-shrink: 0;
      width: 44px;
      align-self: stretch;
      border-radius: var(--rp-radius-md);
      background: var(--rp-surface-strong);
    }
    .gym-icon {
      font-size: 28px;
      width: 28px;
      height: 28px;
      line-height: 28px;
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
      flex-direction: column;
      gap: 8px;
      border-top: 1px solid var(--rp-outline);
      padding-top: 12px;
    }
    .raid-footer-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }
    .raid-progress-row {
      display: flex;
      flex-direction: column;
      gap: 4px;
    }
    .raid-progress-top {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .progress-count {
      font-size: 0.85rem;
      opacity: 0.85;
      text-align: center;
      margin-left: 26px;
      margin-right: 40px;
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
    .progress-track {
      flex: 1;
      min-width: 0;
      height: 8px;
      border-radius: var(--rp-radius-pill);
      background: var(--rp-surface-strong);
      overflow: hidden;
    }
    .progress-fill {
      height: 100%;
      border-radius: inherit;
      background: var(--rp-accent);
      transition: width 0.2s ease;
    }
    .confirm-button.confirmed {
      color: var(--rp-accent);
      background: color-mix(in srgb, var(--rp-accent) 14%, transparent);
    }
    .raid-footer-actions {
      display: flex;
      align-items: center;
      gap: 4px;
    }
    .copy-button,
    .delete-button {
      opacity: 0.7;
    }
    .copy-button:hover,
    .delete-button:hover {
      opacity: 1;
    }
    .delete-button:hover {
      color: #e5484d;
    }
  `,
})
export class RaidCardComponent {
  private readonly sanitizer = inject(DomSanitizer);
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);
  private readonly formatService = inject(FormatService);

  /** Raid a representar; el caller la pasa tal cual viene del listado. */
  readonly raid = input.required<Raid>();

  /** Clic (o Enter) sobre la card: abrir el modal de mapa del gimnasio. */
  readonly openMap = output<Raid>();
  /** Clic en eliminar; lleva el `$event` para que el caller haga stopPropagation. */
  readonly delete = output<{ raid: Raid; event: Event }>();
  /** Clic en confirmar/quitar confirmación; igual que `delete` con `$event`. */
  readonly toggleConfirm = output<{ raid: Raid; event: Event }>();

  /** Máximo de la barra de progreso, expuesto al template. */
  readonly maxConfirmed = MAX_CONFIRMED;

  /** Tinte de la card: color del primer tipo del jefe. */
  readonly bossTint = computed(() => this.colorOf(this.firstType()));

  /** Fondo del panel del sprite; superficie neutra si la raid no trae tipos. */
  readonly panelColor = computed(() => {
    const type = this.firstType();
    return type ? this.colorOf(type) : 'var(--rp-surface-strong)';
  });

  /** Porcentaje de la barra (0–100), clampado al máximo para no desbordar. */
  readonly progressPercent = computed(() =>
    Math.min(100, (this.raid().confirmedCount / MAX_CONFIRMED) * 100),
  );

  /** Texto accesible del progreso, expuesto solo a asistencias técnicas. */
  readonly confirmedText = computed(
    () => `${this.raid().confirmedCount} de ${MAX_CONFIRMED} confirmados`,
  );

  /** Conteo visible debajo de la barra, en formato `N de 20`. */
  readonly confirmedShort = computed(() => `${this.raid().confirmedCount} de ${MAX_CONFIRMED}`);

  /** Color del icono del gimnasio según el equipo (`gymColor`). */
  readonly gymColorHex = computed(() => GYM_COLORS[this.raid().gymColor]);

  /**
   * Etiqueta de distancia con 1 decimal y contexto (p. ej. "3,2 km"); vacía
   * cuando la raid no trae `distanceKm` (filtro de cercanía inactivo).
   */
  readonly distanceLabel = computed(() => {
    const distanceKm = this.raid().distanceKm;
    return distanceKm === null || distanceKm === undefined ? '' : formatDistanceKm(distanceKm);
  });

  private firstType(): string {
    return this.raid().bossTypes[0] ?? '';
  }

  private colorOf(type: string): string {
    return (POKEMON_TYPE_COLORS as Record<string, string>)[type] ?? '#919AA2';
  }

  /**
   * Sprite del jefe: ilustración oficial shiny si está marcado, normal en caso
   * contrario; null si no hay sprite (el template muestra el icono de fallback).
   * `computed` para que el sanitizer solo se ejecute cuando cambia la raid,
   * igual que `bossTint`/`panelColor`. El tipo se infiere (SafeResourceUrl | null)
   * porque la URL confiable de Angular no es asignable a `string`.
   */
  readonly spriteUrl = computed(() => {
    const raid = this.raid();
    const url = raid.bossShiny ? raid.sprites?.front_shiny : raid.sprites?.front_default;
    return url ? this.sanitizer.bypassSecurityTrustResourceUrl(url) : null;
  });

  /**
   * Copia al portapapeles el texto formateado para redes sociales, reutilizando
   * el formato del formulario (`FormatService`) sin línea de Mapa; si la raid
   * no trae nivel, el texto omite la línea de nivel.
   */
  copy(): void {
    const raid = this.raid();
    const date = new Date(raid.raidTime);
    const pad = (n: number): string => String(n).padStart(2, '0');
    const data: RaidFormData = {
      bossId: raid.bossId,
      bossName: raid.bossName,
      bossTypes: raid.bossTypes,
      bossShiny: raid.bossShiny,
      bossDark: raid.bossDark,
      levelId: raid.level?.id ?? '',
      gymColor: raid.gymColor,
      weatherBoosted: raid.weatherBoosted,
      round: raid.round,
      mapUrl: false,
      time: `${pad(date.getHours())}:${pad(date.getMinutes())}`,
      confirmed: raid.confirmedCount,
    };
    const text = this.formatService.buildFormat(data, raid.gym, raid.level);
    this.clipboard.copy(text);
    this.snackBar.open('Texto copiado al portapapeles', 'Cerrar', { duration: 5000 });
  }
}
