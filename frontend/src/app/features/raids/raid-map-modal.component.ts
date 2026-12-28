import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';

import type { Raid } from '@features/raids/models/raid';
import { buildOsmEmbedUrl } from '@shared/utils/osm';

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
 * OpenStreetMap (`export/embed.html') que ya usa el formulario, porque la
 * página principal de OSM bloquea el framing con su CSP.
 */
@Component({
  selector: 'app-raid-map-modal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatDialogModule, MatButtonModule, MatIconModule],
  templateUrl: './raid-map-modal.component.html',
  styleUrl: './raid-map-modal.component.scss',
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
    const { latitude, longitude } = this.raid.gym.coordinates;
    return this.sanitizer.bypassSecurityTrustResourceUrl(buildOsmEmbedUrl(latitude, longitude));
  });

  close(): void {
    this.dialogRef.close();
  }
}
