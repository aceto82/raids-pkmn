# Proposal

## Why

La revisión consolidada (`revisiones/2026-12-16-informe-revision-consolidado.md`, puntos importantes 3 y 4 de Frontend) señala dos carencias de higiene/performance que siguen vigentes:

1. **Sin lazy loading**: `app.routes.ts` importa los 3 componentes de página de forma eagerly, arrastrando Angular Material al bundle inicial, y no existe ruta comodín — cualquier URL inválida deja la página en blanco sin mensaje.
2. **Sin `OnPush` en los contenedores**: ningún componente de página (`gym`, `gyms`, `raids`, `raid-map-modal`, `pokemon-search`, `header`) usa `ChangeDetectionStrategy.OnPush`. Los subcomponentes extraídos después de la revisión (`gym-card`, `raid-card`, `pager`, `type-pill`, `list-state`) sí lo usan, pero los contenedores continúan con detección de cambios `Default`.

La app ya migró a zoneless (`provideZonelessChangeDetection`) y es signals-first, por lo que OnPush en los contenedores es la práctica recomendada pendiente y reduce el árbol Material que se comprueba en cada notificación de señal. Los 6 componentes no usan `ChangeDetectorRef`, `markForCheck` ni `async` pipe, por lo que la migración es segura.

## What Changes

- Cargar los componentes de página (`GymsComponent`, `GymComponent`, `RaidsComponent`) de forma lazy con `loadComponent`, generando chunks por ruta; el guard `gymSelectedGuard` permanece eager por ser chico y dependecer de la ruta `/formato`.
- Agregar la ruta comodín `{ path: '**', redirectTo: '' }` para que cualquier URL desconocida vuelva al inicio en lugar de mostrar una página en blanco.
- Aplicar `ChangeDetectionStrategy.OnPush` a los 6 componentes de página (`gym`, `gyms`, `raids`, `raid-map-modal`, `pokemon-search`, `header`).

No hay breaking changes: no se modifican rutas existentes, ni la API, ni el comportamiento observable de navegación (salvo el nuevo redirect de rutas desconocidas).

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `frontend`: nuevo requirement sobre el manejo de rutas desconocidas — la aplicación SHALL redirigir cualquier URL no reconocida a la página de inicio en lugar de dejar la página en blanco. El lazy loading y la estrategia OnPush son detalles de implementación que no cambian requirements existentes.

## Impact

- **Código**: `frontend/src/app/app.routes.ts` (lazy loading + wildcard); los 6 componentes de página listados arriba (solo la propiedad `changeDetection` del decorador `@Component`).
- **Build**: el bundle inicial deja de incluir los chunks de las páginas; se generan chunks por ruta. Los budgets de `angular.json` podrían ajustarse tras medir.
- **Tests**: los specs de los componentes afectados podrían requerir ajustes menores si el lazy loading cambia cómo se resuelven las dependencias en `TestBed` (los specs existentes de `gyms`, `pokemon-search`, `raids` ya existen).
- **APIs/dependencias**: sin cambios. No se agregan dependencias npm.