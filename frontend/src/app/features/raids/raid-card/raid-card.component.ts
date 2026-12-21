import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatRippleModule } from '@angular/material/core';
import { MatTooltipModule } from '@angular/material/tooltip';

import { POKEMON_TYPE_COLORS } from '@shared/utils/pokemon-type-colors';
import type { Raid } from '@features/raids/models/raid';
import { TypePillComponent } from '@shared/ui/type-pill/type-pill.component';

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
              <span class="badge badge-shiny">✨ Shiny</span>
            }
            @if (raid().bossDark) {
              <span class="badge">Oscuro</span>
            }
            @if (raid().weatherBoosted) {
              <span class="badge badge-weather">
                <img class="badge-icon" src="assets/weather-boost.svg" alt="" aria-hidden="true" />
                Potenciado por el clima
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
        <mat-icon class="gym-icon" aria-hidden="true">place</mat-icon>
        <div class="raid-gym-text">
          <span class="raid-gym-name">{{ raid().gym.name }}</span>
          <span class="raid-gym-address">{{ raid().gym.address }}</span>
        </div>
      </div>

      <div class="raid-footer">
        <div class="raid-meta">
          <span class="meta-item">
            <mat-icon class="meta-icon" aria-hidden="true">schedule</mat-icon>
            {{ raid().raidTime | date: 'h:mm a' }}
          </span>
          <span class="meta-item raid-count">
            <mat-icon class="meta-icon" aria-hidden="true">group</mat-icon>
            {{ raid().confirmedCount }} confirmados
          </span>
        </div>
        <div class="raid-footer-actions">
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
          <button
            mat-stroked-button
            type="button"
            class="confirm-button"
            [class.confirmed]="raid().confirmedByMe"
            (click)="toggleConfirm.emit({ raid: raid(), event: $event })"
            [attr.aria-pressed]="raid().confirmedByMe"
          >
            <mat-icon>{{ raid().confirmedByMe ? 'remove_circle' : 'add_circle' }}</mat-icon>
            {{ raid().confirmedByMe ? 'Quitar confirmación' : 'Confirmar asistencia' }}
          </button>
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
  `,
})
export class RaidCardComponent {
  private readonly sanitizer = inject(DomSanitizer);

  /** Raid a representar; el caller la pasa tal cual viene del listado. */
  readonly raid = input.required<Raid>();

  /** Clic (o Enter) sobre la card: abrir el modal de mapa del gimnasio. */
  readonly openMap = output<Raid>();
  /** Clic en eliminar; lleva el `$event` para que el caller haga stopPropagation. */
  readonly delete = output<{ raid: Raid; event: Event }>();
  /** Clic en confirmar/quitar confirmación; igual que `delete` con `$event`. */
  readonly toggleConfirm = output<{ raid: Raid; event: Event }>();

  /** Tinte de la card: color del primer tipo del jefe. */
  readonly bossTint = computed(() => this.colorOf(this.firstType()));

  /** Fondo del panel del sprite; superficie neutra si la raid no trae tipos. */
  readonly panelColor = computed(() => {
    const type = this.firstType();
    return type ? this.colorOf(type) : 'var(--rp-surface-strong)';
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
}
