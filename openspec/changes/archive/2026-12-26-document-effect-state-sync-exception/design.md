# Design

## Context

El informe de revisión frontend de 2026-12-26 marcó cuatro usos de `effect()` para sincronizar estado. El análisis de los cuatro sitios (ver propuesta) muestra que no son equivalentes: dos son side-effects genuinos y uno no admite derivación pura. La versión instalada de `@ngrx/signals` (22.0.1) no ofrece `withResource` para que un store posea su `httpResource`; solo hay extensiones de `resource()` y `rxMethod` (Observable-based), así que "mover el recurso al store" relocalizaría el `effect()` sin eliminarlo.

## Goals / Non-Goals

**Goals:**

- Registrar la regla de uso de `effect()` en la spec `frontend` y en `AGENTS.md`.
- Dejar constancia en los cuatro sitios existentes para que futuras revisiones no los re-marquen como deuda.

**Non-Goals:**

- Refactorizar ningún `effect()` ni cambiar comportamiento, orden de entidades, rollback ni semántica de restore (D3/D4/D5).
- Introducir `withResource`, `rxMethod` ni signal-forms.

## Decisions

### Decisión 1: `raids` mantiene el `effect()` `httpResource → RaidListStore`

`RaidListStore.entities` es la fuente del template y recibe mutaciones imperativas: eventos SSE (`applyAttendance`, `removeRaid`), toggle optimista con rollback (D4) y borrado optimista que restaura la colección completa (D5). Una derivación `computed` desde `listResource.value()` sobrescribiría esas mutaciones en cada recomputación. La alternativa (modelo base + overlay local por id) reimplementaría rollback y orden por un beneficio no visible; se descarta. El `effect()` actual, con su guard `hasValue()`, ya es el punto único de entrada del recurso.

### Decisión 2: `gyms` mantiene el `effect()` por ahora, aunque admite derivación

`GymsListStore.gyms`/`totalPages` solo se escriben desde el recurso, así que un `computed` (cache restaurada cuando `query === null`, D3, frente a `listResource.value()`) sería viable, con la persistencia de cache movida a `ngOnDestroy`. Se deja fuera de este change: toca la semántica de restore y el debounce del `query` por un cambio puramente estilístico, y mezclarlo con una tarea de documentación inflaría el riesgo. Queda como candidato futuro si se quiere eliminar el patrón por principio.

### Decisión 3: `pokemon-search` y `gym-form` son side-effects legítimos

Emitir `selectedPokemon` al resolver el detalle (con `null` ante error y re-emisión forzada con `reload()` al reseleccionar el mismo id) y `patchValue` sobre un `FormGroup` desde `editingGym` son mutaciones de APIs imperativas externas: exactamente el uso reservado a `effect()`. Las alternativas (`toObservable` + suscripción RxJS, signal-forms experimentales) son peores o no están adoptadas. En `gym-form`, el `effect()` no entra en bucle porque `patchValue` no invalida `editingGym`.

### Decisión 4: los `effect()` de los mapas Leaflet quedan fuera de la excepción

`gym-map-picker` y `nearby-gyms-map` sincronizan marcadores imperativos de Leaflet (guardados por `ready`/`lastEmitted`): side-effects sobre una librería externa, no sincronización de estado Angular. No requieren constancia nueva.

## Risks / Trade-offs

- [La regla se lee como permiso para usar `effect()` libremente] → La spec exige que cada sitio cite la excepción y reserva la refactorización para usos sin encaje; `AGENTS.md` repite la preferencia por `computed`/`linkedSignal`.
- [Alguien refactoriza `raids` a `computed` creyendo que es deuda] → La Decisión 1 y el comentario del sitio explican qué mutaciones se perderían.
- [La documentación diverge del código en el futuro] → Los comentarios de los cuatro sitios enlazan a esta regla; un nuevo `effect()` sin encaje es un hallazgo de revisión.
