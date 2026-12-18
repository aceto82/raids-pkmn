# Tasks

## 1. Lazy loading de las rutas de página

- [x] 1.1 Convertir `frontend/src/app/app.routes.ts` para cargar `GymsComponent`, `GymComponent` y `RaidsComponent` con `loadComponent` (chunks por ruta), manteniendo `gymSelectedGuard` eager y las mismas rutas/paths existentes. Verificación: `pnpm --dir frontend build` compila y `pnpm --dir frontend test` pasa (ajustar specs si el lazy loading afecta la resolución de dependencias en `TestBed`).
- [x] 1.2 Verificar que el bundle inicial ya no incluye los componentes de página: revisar los chunks generados en `pnpm --dir frontend build` (salida de `angular.json`/`dist`) y confirmar que aparecen chunks separados por ruta.

## 2. Ruta comodín

- [x] 2.1 Agregar `{ path: '**', redirectTo: '' }` al final de las rutas en `frontend/src/app/app.routes.ts`. Verificación: spec de rutas o prueba manual de que una URL desconocida (ej. `/ruta-inexistente`) redirige al inicio mostrando el listado de gimnasios; `pnpm --dir frontend test` pasa.

## 3. OnPush en los componentes de página

- [x] 3.1 Agregar `changeDetection: ChangeDetectionStrategy.OnPush` a `gym.component.ts`, `gyms.component.ts`, `raids.component.ts`, `raid-map-modal.component.ts`, `pokemon-search.component.ts` y `header.component.ts` (importando `ChangeDetectionStrategy` de `@angular/core`). Verificación: `pnpm --dir frontend test` pasa sin cambios de UI observables (los componentes no usan `ChangeDetectorRef`/`markForCheck`/`async` pipe).

## 4. Verificación integral

- [x] 4.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y confirmar que ambos quedan en verde; ejecutar `pnpm test` y confirmar que toda la suite pasa.