import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';

import { Raid } from '../../models/raid';

/**
 * Contrato de datos del diálogo: única forma que puede tener el payload que
 * `openMap` pasa a `RaidMapModalComponent`. El llamador lo construye con tipo
 * explícito para que cualquier deriva de la forma se detecte en compilación.
 */
export interface RaidMapModalData {
  raid: Raid;
}

/**
 * Modal con el mapa del gimnasio de una raid (change
 * add-raid-persistence-and-realtime). Reutiliza el endpoint de embedding de
 * OpenStreetMap (`export/embed.html`) que ya usa el formulario, porque la
 * página principal de OSM bloquea el framing con su CSP.
 */
@Component({
  selector: 'app-raid-map-modal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <h2 mat-dialog-title class="modal-title">
      <mat-icon class="gym-icon" aria-hidden="true">place</mat-icon>
      {{ raid.gym.name }}
    </h2>
    <mat-dialog-content>
      <p class="address">{{ raid.gym.address }}</p>
      <div class="map">
        <iframe
          [src]="mapUrl()"
          width="100%"
          height="320"
          frameborder="0"
          loading="lazy"
          [title]="'Mapa del gimnasio ' + raid.gym.name"
        ></iframe>
      </div>
      <p class="coords">
        <mat-icon class="coords-icon" aria-hidden="true">pin_drop</mat-icon>
        {{ raid.gym.coordinates.latitude }}, {{ raid.gym.coordinates.longitude }}
      </p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" (click)="close()">Cerrar</button>
    </mat-dialog-actions>
  `,
  styles: [
    `
      .modal-title {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 1.2rem;
      }
      .gym-icon {
        color: var(--rp-accent);
      }
      .address {
        margin: 0 0 12px;
        opacity: 0.8;
      }
      .map {
        border-radius: var(--rp-radius-md);
        overflow: hidden;
        border: 1px solid var(--rp-outline);
      }
      .map iframe {
        display: block;
      }
      .coords {
        display: flex;
        align-items: center;
        gap: 4px;
        margin: 12px 0 0;
        font-size: 0.85rem;
        opacity: 0.75;
      }
      .coords-icon {
        font-size: 18px;
        width: 18px;
        height: 18px;
      }
    `,
  ],
})
export class RaidMapModalComponent {
  private readonly dialogRef = inject(MatDialogRef<RaidMapModalComponent>);
  private readonly sanitizer = inject(DomSanitizer);
  private readonly modalData = inject<RaidMapModalData>(MAT_DIALOG_DATA);

  /** Raid cuyo gimnasio se muestra en el modal. */
  readonly raid = this.modalData.raid;

  /**
   * URL del mapa centrado en las coordenadas del gimnasio (bbox ~500 m define
   * el zoom), con el marcador del gimnasio.
   */
  readonly mapUrl = computed(() => {
    const { latitude: lat, longitude: lon } = this.raid.gym.coordinates;
    const delta = 0.005;
    const bbox = `${lon - delta},${lat - delta},${lon + delta},${lat + delta}`;
    return this.sanitizer.bypassSecurityTrustResourceUrl(
      `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=transportmap&marker=${lat},${lon}`,
    );
  });

  close(): void {
    this.dialogRef.close();
  }
}
