import { Injectable } from '@angular/core';
import { type PreloadingStrategy, type Route } from '@angular/router';
import { type Observable, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

/**
 * Estrategia de preloading de las rutas lazy alcanzables (change
 * frontend-review-followups, decisión D3): tras la navegación inicial precarga
 * las rutas sin guard (`raids`, `nuevo`, `mios`) y omite las protegidas
 * (`admin` vía `adminGuard`, `formato` vía `gymSelectedGuard`), cuyos guards
 * redirigen a quien no puede entrarlas, de modo que no se paga su chunk en el
 * arranque de usuarios que nunca las visitan.
 *
 * A diferencia de `PreloadAllModules`, que descarga todos los chunks lazy, esta
 * estrategia mantiene el arranque enfocado en lo alcanzable sin sesión
 * adicional. Los errores de precarga se tragan y se completan con `null`:
 * precargar nunca debe afectar el arranque ni la navegación.
 */
@Injectable({ providedIn: 'root' })
export class MainRoutesPreloadStrategy implements PreloadingStrategy {
  preload(route: Route, fn: () => Observable<unknown>): Observable<unknown> {
    if (this.isGuarded(route)) {
      return of(null);
    }
    return fn().pipe(catchError(() => of(null)));
  }

  /** Una ruta es inalcanzable sin guardar si declara algún guard de ruta. */
  private isGuarded(route: Route): boolean {
    return Boolean(
      route.canActivate?.length || route.canMatch?.length || route.canActivateChild?.length,
    );
  }
}
