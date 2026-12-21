import { Injectable, signal } from '@angular/core';

import type { Gym } from '@features/gyms/models/gym';

/**
 * Estado compartido: gimnasio seleccionado por el usuario.
 *
 * `GymsComponent` lo setea al seleccionar un gimnasio y `RaidFormComponent` lo lee al
 * cargar el formulario. Mismo patrón que `setGymSel`/`getGymSel` de raids-bcabja.
 */
@Injectable({ providedIn: 'root' })
export class GymSelectionService {
  selectedGym = signal<Gym | null>(null);

  /**
   * Marca un gimnasio como seleccionado.
   */
  select(gym: Gym): void {
    this.selectedGym.set(gym);
  }

  /**
   * Limpia la selección.
   */
  clear(): void {
    this.selectedGym.set(null);
  }
}
