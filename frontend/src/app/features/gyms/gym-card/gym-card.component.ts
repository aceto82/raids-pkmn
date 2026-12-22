import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatCardModule } from '@angular/material/card';
import { MatRippleModule } from '@angular/material/core';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';

import type { Gym } from '@features/gyms/models/gym';
import { formatDistanceKm } from '@shared/utils/geo-distance';

/**
 * Tarjeta de gimnasio del listado inicial (variante B del diseño Raycast
 * 3003:974): ícono + título + acción arriba, descripción y fila de métricas
 * abajo. Extraída de `GymsComponent` (change extract-frontend-subcomponents).
 *
 * La tarjeta entera es clickeable y emite `selected`; el botón "Seleccionar"
 * reemite la misma acción sin burbujear al root y el botón de coordenadas
 * copia al portapapeles sin seleccionarla.
 */
@Component({
  selector: 'app-gym-card',
  standalone: true,
  imports: [MatCardModule, MatRippleModule, MatIconModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <mat-card matRipple class="gym-card" (click)="selected.emit(gym())">
      <div class="gym-head">
        <span class="gym-icon" aria-hidden="true">
          <mat-icon>place</mat-icon>
        </span>
        <h2 class="gym-title">{{ gym().name }}</h2>
        <button class="gym-select" (click)="selected.emit(gym()); $event.stopPropagation()">
          Seleccionar
        </button>
      </div>
      <p class="gym-desc">{{ gym().address }}</p>
      <div class="gym-meta">
        <!-- Distancia al punto del filtro de cercanía (change
             add-geolocation-distance-filter): solo existe cuando el filtro está
             activo; sin él la tarjeta mantiene su presentación actual. -->
        @if (distanceLabel(); as distance) {
          <span class="meta-item meta-distance">
            <mat-icon class="meta-icon" aria-hidden="true">near_me</mat-icon>
            {{ distance }}
          </span>
        }
        <span class="meta-item">
          <mat-icon class="meta-icon" aria-hidden="true">location_city</mat-icon>
          {{ gym().city }}
        </span>
        <!-- Coordenadas fusionadas con el botón de copiado:
             el texto visible son las coordenadas y el tooltip
             es "Copiar coordenadas" (title + aria-label). -->
        <button
          type="button"
          class="meta-item meta-copy"
          title="Copiar coordenadas"
          aria-label="Copiar coordenadas"
          (click)="copyCoordinates(); $event.stopPropagation()"
        >
          <mat-icon class="meta-icon" aria-hidden="true">pin_drop</mat-icon>
          {{ gym().coordinates.latitude }}, {{ gym().coordinates.longitude }}
        </button>
      </div>
    </mat-card>
  `,
  styles: `
    .gym-card {
      position: relative;
      cursor: pointer;
      border-radius: var(--rp-radius-md);
      background: var(--rp-surface);
      border: 1px solid var(--rp-outline);
      box-shadow: var(--rp-elevation-1);
      padding: 20px 24px;
      transition:
        box-shadow var(--rp-transition-normal),
        transform var(--rp-transition-normal);
      overflow: hidden;
    }

    /* Hover: elevación + desplazamiento, solo en dispositivos con mouse. */
    @media (hover: hover) {
      .gym-card:hover {
        box-shadow: var(--rp-elevation-2);
        transform: translateY(-2px);
      }
    }

    /* Click: pulsación breve antes de ejecutar la acción. */
    .gym-card:active {
      transform: scale(0.99);
      box-shadow: var(--rp-elevation-1);
    }

    .gym-head {
      display: flex;
      align-items: center;
      gap: 16px;
    }

    /* Ícono de acento (D2): el modelo Gym no expone color de equipo, así que
     el indicador discreto del acento vive en el ícono. */
    .gym-icon {
      flex: none;
      width: 32px;
      height: 32px;
      border-radius: 8px;
      background: linear-gradient(135deg, #8b5cf6, var(--rp-accent));
      display: flex;
      align-items: center;
      justify-content: center;
      color: #ffffff;
    }
    .gym-icon mat-icon {
      font-size: 18px;
      width: 18px;
      height: 18px;
    }

    .gym-title {
      margin: 0;
      flex: 1;
      font-size: 16px;
      font-weight: 600;
      color: var(--rp-text);
    }

    .gym-select {
      flex: none;
      border: none;
      border-radius: var(--rp-radius-sm);
      background: var(--rp-surface-strong);
      color: var(--rp-text);
      padding: 8px 18px;
      font:
        500 14px 'Inter',
        'Roboto',
        sans-serif;
      letter-spacing: 0.2px;
      cursor: pointer;
    }

    .gym-desc {
      margin: 12px 0 0;
      font-size: 15px;
      color: var(--rp-text-muted);
    }

    .gym-meta {
      margin: 16px 0 0;
      display: flex;
      align-items: center;
      gap: 24px;
    }
    .meta-item {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 13px;
      color: var(--rp-text-muted);
      font-variant-numeric: tabular-nums;
    }
    .meta-icon {
      font-size: 16px;
      width: 16px;
      height: 16px;
      opacity: 0.8;
    }

    /* Coordenadas como botón de copiado: aspecto muted del meta
     (heredado de .meta-item) con hover que aclara el texto. */
    .meta-copy {
      margin-left: auto;
      border: none;
      background: transparent;
      cursor: pointer;
      transition: color 0.15s ease;
    }
    .meta-copy:hover {
      color: var(--rp-text);
    }
  `,
})
export class GymCardComponent {
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);

  /** Gimnasio que representa la tarjeta. */
  readonly gym = input.required<Gym>();

  /** El usuario quiere seleccionar este gimnasio (tarjeta o botón "Seleccionar"). */
  readonly selected = output<Gym>();

  /**
   * Etiqueta de distancia con 1 decimal y contexto (p. ej. "3,2 km"); vacía
   * cuando la raid no trae `distanceKm` (filtro de cercanía inactivo).
   */
  readonly distanceLabel = computed(() => {
    const distanceKm = this.gym().distanceKm;
    return distanceKm === null || distanceKm === undefined ? '' : formatDistanceKm(distanceKm);
  });

  /**
   * Copia las coordenadas del gimnasio al portapapeles.
   */
  copyCoordinates(): void {
    const { latitude, longitude } = this.gym().coordinates;
    this.clipboard.copy(`${latitude}, ${longitude}`);
    this.snackBar.open('Coordenadas copiadas al portapapeles');
  }
}
