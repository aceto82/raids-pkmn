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
  templateUrl: './gym-card.component.html',
  styleUrl: './gym-card.component.scss',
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
    // `Clipboard.copy()` devuelve si la escritura realmente tuvo lugar (el API
    // async del portapapeles puede fallar); el éxito solo se anuncia si es true.
    if (this.clipboard.copy(`${latitude}, ${longitude}`)) {
      this.snackBar.open('Coordenadas copiadas al portapapeles');
    } else {
      this.snackBar.open('No se pudieron copiar las coordenadas al portapapeles');
    }
  }
}
