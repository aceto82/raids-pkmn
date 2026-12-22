import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { CurrentUserService } from '@core/http/current-user.service';

/**
 * Guarda la ruta `/admin` de gimnasios: exige rol `admin`. Espera a que la
 * carga de `GET /api/v1/me` termine antes de decidir (change
 * gym-moderation-frontend).
 */
export const adminGuard: CanActivateFn = async () => {
  const currentUser = inject(CurrentUserService);
  const router = inject(Router);

  await currentUser.loaded;
  if (!currentUser.isAdmin()) {
    return router.navigate(['/']);
  }
  return true;
};
