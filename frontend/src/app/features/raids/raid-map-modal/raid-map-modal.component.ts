import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';

import type { Raid } from '@features/raids/models/raid';
import { GymMapEmbedComponent } from '@shared/ui/gym-map-embed/gym-map-embed.component';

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
 * add-raid-persistence-and-realtime). El iframe lo aporta
 * `GymMapEmbedComponent` (change add-public-raid-share-view), el mismo que usa
 * la vista pública de una raid.
 */
@Component({
  selector: 'app-raid-map-modal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatDialogModule, MatButtonModule, MatIconModule, GymMapEmbedComponent],
  templateUrl: './raid-map-modal.component.html',
  styleUrl: './raid-map-modal.component.scss',
})
export class RaidMapModalComponent {
  private readonly dialogRef = inject(MatDialogRef<RaidMapModalComponent>);
  private readonly modalData = inject<RaidMapModalData>(MAT_DIALOG_DATA);

  /** Raid cuyo gimnasio se muestra en el modal. */
  readonly raid = this.modalData.raid;

  close(): void {
    this.dialogRef.close();
  }
}
