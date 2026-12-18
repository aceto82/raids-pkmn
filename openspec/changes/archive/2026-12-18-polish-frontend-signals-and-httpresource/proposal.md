# Proposal

## Why

La revisión consolidada (`revisiones/2026-12-16-informe-revision-consolidado.md`, puntos 6 y 7 de "Hallazgos importantes del Frontend") señaló llamadas a métodos en templates dentro de `@for` y estado async gestionado a mano. Gran parte ya fue resuelto por los cambios `extract-frontend-subcomponents` y el arreglo de la race condition del buscador (verificado sobre el código actual), pero quedan restas vivas de bajo costo que completan la alineación con las prácticas de Angular 22 (signals-first, `computed` memoizado, `httpResource`).

## What Changes

- Convertir `spriteUrl()` de `RaidCardComponent` de método invocado en el template a `computed` (el sanitizer ya no se ejecuta en cada ciclo de change detection, consistente con `bossTint`/`panelColor` del mismo componente).
- Reemplazar el método `typeIcon(type)` de `GymComponent` llamado en el `@for` del template por un `computed` o pipe memoizado, eliminando la última llamada a método por ítem en un ciclo de render.
- Valorar y, si encaja, migrar la búsqueda de `PokemonSearchComponent` a `httpResource()`: colapsaría el pipe manual `switchMap`/`tap`/`catchError` y la triplete `loading`/`error`/`pokemonOptions` por el estado derivado del resource (con cancelación y dedupe incluidos). Si la migración resultara contraproducente (p. ej. por la interacción con `searchControl` y el debounce), se documenta la decisión y se mantiene el código actual.
- **Sin cambios de comportamiento**: es un refactor interno; la UI, las peticiones y los estados observables no cambian.

Quedan explícitamente **fuera de alcance**: `RaidsComponent` y `GymsComponent` (su estado async está acoplado a SSE y al caché del `GymsListStore` respectivamente; `httpResource` no los modela bien) y el `searchTimer` de `GymsComponent` (hallazgo distinto, punto 8 del informe).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. Este cambio es un refactor puro: no cambia ningún requisito a nivel de comportamiento (verificado contra `openspec/specs/frontend`, que no exige detalles de implementación como `subscribe` manual o `httpResource`). Por eso el change marca `skip_specs: true`.

## Impact

- **Código**: `frontend/src/app/component/raids/raid-card/raid-card.component.ts`, `frontend/src/app/component/gym/gym.component.ts` (+ su template), y posiblemente `frontend/src/app/component/pokemon-search/pokemon-search.component.ts` (+ su spec).
- **APIs/dependencias**: ninguna nueva; `httpResource` forma parte de `@angular/core` (Angular 22).
- **Tests**: los specs de `raid-card`/`gym`/`pokemon-search` deben seguir en verde; si se migra a `httpResource`, el spec de `pokemon-search` se adapta al nuevo mecanismo de estado.