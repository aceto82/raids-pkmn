import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { toObservable } from '@angular/core/rxjs-interop';
import { filter, firstValueFrom } from 'rxjs';

import { CurrentUserService } from '@core/http/current-user.service';

/**
 * Guarda la ruta `/admin` de gimnasios: exige rol `admin`. Espera a que la
 * carga de `GET /api/v1/me` termine antes de decidir (change
 * gym-moderation-frontend; change modernize-pre-signal-patterns: antes esperaba
 * un `loaded` que era un `Promise` manual y ahora el `ready` derivado del
 * `httpResource` del servicio).
 */
export const adminGuard: CanActivateFn = async () => {
  const currentUser = inject(CurrentUserService);
  const router = inject(Router);

  await firstValueFrom(toObservable(currentUser.ready).pipe(filter(Boolean)));
  if (!currentUser.isAdmin()) {
    return router.navigate(['/']);
  }
  return true;
};
