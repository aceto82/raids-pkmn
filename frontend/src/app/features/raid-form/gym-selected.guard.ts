import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { GymSelectionService } from '@features/gyms/gym-selection.service';

/**
 * Guarda la ruta `/formato`: si no hay ningún gimnasio seleccionado, redirige a `/`.
 */
export const gymSelectedGuard: CanActivateFn = () => {
  const gymSelection = inject(GymSelectionService);
  const router = inject(Router);

  if (!gymSelection.selectedGym()) {
    return router.navigate(['/']);
  }
  return true;
};
