# Proposal

## Why

La revisión consolidada (2026-12-16) identificó hallazgos importantes en el frontend relacionados con la gestión de estado async: tripletas manuales `loading`/`error`/datos con `subscribe` manual repetidas en tres componentes (punto 7), un timer de búsqueda sin limpieza al destruir y props inyectadas públicas en `GymsComponent` (punto 8), y una race condition en la búsqueda de Pokémon (punto 5, ya resuelta en el código con `switchMap` + `takeUntilDestroyed`). Las primitivas `resource()`/`httpResource()` de Angular 22 resuelven los tres problemas de una sola vez: cancelación y dedupe automáticos, sin timers ni suscripciones que sobrevivan a la destrucción del componente, y menos boilerplate.

## What Changes

- Migrar la gestión de estado async de `GymsComponent`, `RaidsComponent` y `PokemonSearchComponent` a `resource()`/`httpResource()`, reemplazando las tripletas manuales `loading`/`error`/datos y los `subscribe` manuales.
- Follow-up de consistencia tras la auditoría post-migración: eliminar `GymsService.getGym` (código muerto, sin llamadores en producción ni en specs), que deja a `GymsService` completamente basado en descriptores, y migrar la carga del catálogo de niveles de `GymComponent` a `httpResource()` (`LevelService.getLevelsRequest()`), eliminando el `subscribe` manual cuya suscripción sobrevivía a la destrucción del componente. Las mutaciones (`createRaid`, `confirmAttendance`, `unconfirmAttendance`, `deleteRaid`) siguen con `HttpClient`/`Observable` por decisión D4: `httpResource` es solo para lecturas.
- `GymsComponent`: eliminar el debounce manual con `setTimeout` y el timer que no se limpia al destruir (punto 8); hacer `private readonly` las props inyectadas `gymsService`, `gymSelection` y `router` (no se usan en el template).
- `RaidsComponent`: integrar las mutaciones de la lista vía SSE/polling con el fetch paginado migrado a `httpResource` — el valor del recurso es de solo lectura, así que el diseño debe decidir cómo encajan las actualizaciones en tiempo real (decisión registrada en `design.md`).
- Preservar el comportamiento de la caché de `GymsListStore` (restaurar la última vista sin re-disparar el fetch) y la garantía de race condition de la búsqueda de Pokémon (ya satisfecha; la migración no debe degradarla).
- Documentar como decisión (en `design.md`) que los servicios devuelven el shape de Spring `Page` (`content`/`totalPages`/`totalElements`/`pageNumber`/`pageSize`) directamente a los componentes, sin mapeo de DTO intermedio.
- Contexto: el punto 5 de la revisión ya está resuelto en el código; este change no lo reabre, pero la migración debe mantener esa garantía.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `frontend`: agregar un requisito sobre la cancelación/limpieza al destruir del estado async del listado de gimnasios — una búsqueda debounced pendiente no debe emitir efectos (ni peticiones huérfanas) después de abandonar la pantalla — en paralelo al requisito ya existente de limpieza de suscripciones de la búsqueda de Pokémon. El resto del comportamiento afectado (paginación en servidor, conservación de la última vista, actualización de raids vía SSE sin recargar, seguridad ante race conditions en la búsqueda) se preserva sin cambio de requisitos.

## Impact

- **Código**: `frontend/src/app/component/gyms/gyms.component.ts`, `frontend/src/app/component/raids/raids.component.ts`, `frontend/src/app/component/pokemon-search/pokemon-search.component.ts`, `frontend/src/app/component/gym/gym.component.ts`, `frontend/src/app/service/gyms.service.ts`, `frontend/src/app/service/pokemons.service.ts`, `frontend/src/app/service/raids.service.ts`, `frontend/src/app/service/level.service.ts` y sus specs de test (`*.spec.ts`). Sin cambios de backend.
- **Dependencias**: ninguna nueva — `resource()`/`httpResource()` forman parte del core de Angular 22.
- **APIs**: sin cambios de endpoints; los servicios siguen devolviendo el shape de Spring `Page` (decisión documentada en `design.md`).
- **Tests**: los tests de componentes se actualizan al nuevo modelo async; los flujos de búsqueda de gimnasios, paginación, listado de raids y búsqueda de Pokémon deben seguir pasando.