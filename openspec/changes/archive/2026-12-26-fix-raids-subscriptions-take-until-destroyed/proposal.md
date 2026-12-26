# Proposal

## Why

`RaidsComponent` gestiona las suscripciones con un `Subscription` manual y suscribe
directamente las peticiones de `toggleConfirm` y `deleteRaid` sin
`takeUntilDestroyed`. Si el componente se destruye con una petición en vuelo, los
handlers `next`/`error` siguen ejecutándose: mutan el store raíz (compartido) y
disparan el snackbar tras la navegación. Además, `deleteRaid` no tiene guard
contra el doble clic (a diferencia de `toggleConfirm`), por lo que un segundo clic
puede disparar un segundo `DELETE` con un snapshot ya desactualizado. El resto de
la aplicación (`gyms`, `pokemon-search`, `raid-realtime`) ya usa
`takeUntilDestroyed(this.destroyRef)`.

## What Changes

- Migrar las suscripciones de `RaidsComponent` a
  `takeUntilDestroyed(this.destroyRef)`: eventos y resincronización del stream,
  `visibilitychange` y las peticiones de confirmación y borrado. Se elimina el
  `Subscription` manual y `ngOnDestroy` queda solo para el temporizador de
  refresco, que se mantiene como está.
- Añadir un guard contra doble clic a `deleteRaid` con un conjunto de borrados
  pendientes, espejo del `pendingToggles` existente.
- Añadir un requisito a la spec `frontend` sobre la limpieza al destruir las
  peticiones de la lista de raids y la protección contra el doble borrado, con
  sus tests.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio modifica comportamiento de una capability existente. -->

### Modified Capabilities

- `frontend`: nuevo requisito de limpieza al destruir las peticiones de la lista
  de raids (confirmación y borrado en vuelo no actualizan el store ni el
  snackbar tras la destrucción) y protección del borrado contra el doble clic.

## Impact

- `frontend/src/app/features/raids/raids.component.ts`: inyección de
  `DestroyRef`, migración de suscripciones, guard de borrado pendiente.
- `frontend/src/app/features/raids/raids.component.spec.ts`: tests de petición
  en vuelo al destruir y de doble clic en eliminar.
- Sin cambios de API, backend ni dependencias.
