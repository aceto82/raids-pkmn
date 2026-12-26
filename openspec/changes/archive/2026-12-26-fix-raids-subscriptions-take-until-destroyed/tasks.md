# Tasks

## 1. Migración a takeUntilDestroyed

- [x] 1.1 Inyectar `DestroyRef` en `RaidsComponent` y migrar las suscripciones de `ngOnInit` (eventos y resincronización del stream y `visibilitychange`) a `.pipe(takeUntilDestroyed(this.destroyRef))`, eliminando el `Subscription` manual; verificar que `pnpm lint` y los tests existentes de pausa del sondeo pasan.
- [x] 1.2 Migrar las peticiones de `toggleConfirm` y `deleteRaid` a `.pipe(takeUntilDestroyed(this.destroyRef))` y dejar `ngOnDestroy` solo para limpiar el temporizador de refresco; verificar que la suite de `raids.component.spec.ts` pasa sin cambios de comportamiento.

## 2. Guard contra doble clic en deleteRaid

- [x] 2.1 Añadir un conjunto `pendingDeletes` a `RaidsComponent` que ignore clics adicionales sobre el control de eliminar mientras un borrado de esa raid está en vuelo y lo libere en `complete`; verificar que el guard es independiente de `pendingToggles` (confirmar y eliminar no se bloquean mutuamente).

## 3. Tests y verificación

- [x] 3.1 Añadir tests en `raids.component.spec.ts`: petición de confirmación y de borrado en vuelo al destruir el componente no actualizan el store ni abren el snackbar; verificar que ambos tests pasan.
- [x] 3.2 Añadir test de doble clic en el control de eliminar: se envía una única petición de borrado y como máximo una notificación; verificar que el test pasa.
- [x] 3.3 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y la suite completa de tests del frontend; verificar que todo queda en verde.

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
