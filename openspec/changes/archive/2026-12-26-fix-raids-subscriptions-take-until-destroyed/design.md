# Design

## Context

Ver `proposal.md` para la motivación. Estado actual de
`frontend/src/app/features/raids/raids.component.ts`:

- Un `Subscription` manual (`subscriptions`) agrupa tres suscripciones de
  `ngOnInit` (eventos y resincronización del stream `RaidRealtimeService` y
  `fromEvent(document, 'visibilitychange')`), canceladas en `ngOnDestroy`.
- `toggleConfirm` y `deleteRaid` suscriben directamente a las peticiones HTTP
  sin mecanismo de cancelación ligado a la destrucción.
- `toggleConfirm` ya guarda contra reentradas con `pendingToggles: Set<string>`;
  `deleteRaid` no tiene guard equivalente.
- El temporizador de refresco (`setInterval` de 60 s) se limpia a mano en
  `ngOnDestroy` y tiene test propio.

Precedente en el repo: `gyms.component.ts`, `pokemon-search.component.ts` y
`raid-realtime.service.ts` inyectan `DestroyRef` y usan
`.pipe(takeUntilDestroyed(this.destroyRef))`.

## Goals / Non-Goals

**Goals:**

- Cancelar todas las suscripciones de `RaidsComponent` al destruirse el
  componente, incluidas las peticiones de confirmación y borrado en vuelo.
- Evitar que un segundo clic en eliminar dispare otra petición mientras el
  borrado está en vuelo.
- Alinear el componente con el patrón ya usado en el resto del frontend.

**Non-Goals:**

- Cambiar el temporizador de refresco ni su limpieza manual.
- Deshabilitar visualmente los controles mientras hay una petición en vuelo
  (el guard es solo de reentrance, como ya hace `toggleConfirm`).
- Refactorizar el resto de suscripciones de otros componentes.

## Decisions

### D1. Migrar las cinco suscripciones a `takeUntilDestroyed(this.destroyRef)`

Se inyecta `DestroyRef` y cada suscripción pasa por
`.pipe(takeUntilDestroyed(this.destroyRef))`: las tres de `ngOnInit` (eventos,
resincronización y `visibilitychange`) y las peticiones de `toggleConfirm` y
`deleteRaid`. Se elimina el `Subscription` manual; `ngOnDestroy` queda solo para
limpiar el temporizador.

Alternativa considerada: migrar solo las dos peticiones y mantener el
`Subscription` para `ngOnInit`. Se descarta porque deja dos mecanismos de
cancelación en el mismo componente y la migración completa es el patrón ya
establecido en `gyms` y `pokemon-search`. La forma de operador
(`.pipe(takeUntilDestroyed(this.destroyRef))`) es la que usan esos componentes;
la forma standalone de `takeUntilDestroyed()` solo vale en el cuerpo de un
constructor o de una función de inyección, no dentro de los métodos
`toggleConfirm`/`deleteRaid`.

### D2. Guard de borrado con un `pendingDeletes: Set<string>` independiente

`deleteRaid` mantiene un conjunto de ids con borrado en vuelo, espejo de
`pendingToggles`: si el id ya está, ignora el clic; si no, lo añade antes de la
petición y lo quita en `complete`. Un conjunto separado (en vez de reutilizar
`pendingToggles`) porque confirmar y eliminar son acciones distintas sobre la
misma raid: reutilizarlo bloquearía confirmar una raid con borrado en vuelo y
viceversa, un acoplamiento que el requisito no pide.

### D3. Con `takeUntilDestroyed`, el handler de error ya no corre tras la destrucción

El rollback optimista de `deleteRaid` (`setCollection(previous)`) y el de
`toggleConfirm` (`upsertRaid(previous)`) solo se ejecutan si la petición falla
mientras el componente vive; tras la destrucción la suscripción se cancela y
ningún handler muta el store ni abre el snackbar. No se añade código de
«después de destrucción»: la cancelación es el mecanismo.

## Risks / Trade-offs

- [La cancelación de una petición en vuelo no revierte la actualización
  optimista si el componente se destruye antes de la respuesta] → Es el
  comportamiento aceptado: el store es root y la próxima visita a la pantalla
  resetea la colección (`raidListStore.reset()` en `ngOnInit`), así que el
  estado se re-sincroniza con el servidor al volver.
- [El handler `complete` que limpia `pendingToggles`/`pendingDeletes` tampoco
  corre tras la destrucción] → No afecta: el conjunto muere con la instancia del
  componente.
- [Regresión en la pausa del sondeo por `visibilitychange`] → La suscripción se
  migra sin cambiar el handler `onVisibilityChange`; los tests existentes de
  pausa/resincronización cubren el comportamiento.
