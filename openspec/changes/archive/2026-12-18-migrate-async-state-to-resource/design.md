# Design

## Context

La motivación está en `proposal.md` (sección Why). Estado actual relevante:

- `GymsComponent`, `RaidsComponent` y `PokemonSearchComponent` gestionan el estado async a mano con tripletas `loading`/`error`/datos y `subscribe` manual (punto 7 de la revisión).
- `GymsComponent` usa además un debounce manual con `setTimeout` que no se limpia al destruir y tiene props inyectadas públicas (punto 8).
- `RaidsComponent` muta la lista vía eventos SSE (`onRealtimeEvent`) y polling (`setInterval`); sus suscripciones ya se limpian en `ngOnDestroy`.
- `GymsListStore` (`@ngrx/signals`, root) conserva la última vista del listado (búsqueda, página, lista, total, scroll, `hasCache`) y la spec exige restaurarla **sin re-disparar el fetch**.
- `PokemonSearchComponent` ya tiene la race condition resuelta (`switchMap` + `takeUntilDestroyed`, punto 5); la migración no debe degradar esa garantía.
- Restricciones: la app es signals-first y ya corre **zoneless** (`provideZonelessChangeDetection()` en `app.config.ts`); Angular 22 trae `httpResource` en el core; los servicios devuelven el shape de Spring `Page` directamente.

## Goals / Non-Goals

**Goals:**

- Migrar la gestión de estado async de los tres componentes a `httpResource()`, eliminando las tripletas manuales y las suscripciones manuales, con cancelación y limpieza al destruir automáticas.
- Eliminar el debounce manual con `setTimeout` de `GymsComponent` y pasar sus props inyectadas a `private readonly`.
- Preservar intacto el comportamiento de los requisitos existentes de la spec `frontend` (paginación en servidor, conservación de la última vista, actualización de raids vía SSE sin recargar, seguridad ante race conditions en la búsqueda).

**Non-Goals:**

- No se introduce un store `withEntities` para raids (punto 9 de la revisión): es un change aparte.
- No se toca el manejo de expiración de sesión en SSE (punto 14) ni el polling → Page Visibility API (punto 15).
- No se añade una capa de mapeo DTO entre servicios y componentes.
- No se cambian endpoints del backend. La migración a zoneless (punto 2) ya se ejecutó en un change previo: este change la da por hecha y no la reabre.

## Decisions

### D1. `httpResource()` en lugar de RxJS (`switchMap` + `takeUntilDestroyed`)

La app es signals-first; `httpResource` expone `value`/`isLoading`/`error` como señales, cancela automáticamente la petición en vuelo cuando cambian los parámetros de la request function y se limpia al destruir el componente. Esto colapsa las tripletas `loading`/`error`/datos sin estado manual.

*Alternativa considerada:* mantener RxJS con `debounceTime`/`switchMap`/`takeUntilDestroyed` — funciona, pero conserva suscripciones y estado manuales, que es justo el patrón que originó la deuda del punto 7.

### D2. Debounce vía señal debounced, no `setTimeout` manual

El input de búsqueda alimenta una señal `term` con `valueChanges.pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed())`; la request function del recurso lee `term()`. Cuando el término cambia, `httpResource` aborta la petición anterior: la garantía de race condition se mantiene (y mejora, porque ahora se cancela también la petición en vuelo, no solo se ignora su respuesta). En `GymsComponent` este patrón reemplaza al `searchTimer` actual (punto 8).

### D3. `GymsComponent`: conservar `GymsListStore` y usar request condicional para el restore

La spec exige restaurar la última vista sin volver a solicitar la lista al servidor. Decisión:

- `GymsListStore` sigue siendo dueño de la vista conservada (búsqueda, página, lista, total, scroll, `hasCache`).
- La request function del recurso devuelve `undefined` cuando el componente se monta con `hasCache()` activo — patrón de request condicional documentado de `httpResource` (la firma acepta `HttpResourceRequest | undefined`): no hay fetch en el restore y la vista conservada se renderiza desde el store.
- Cuando el recurso resuelve (cambio de búsqueda o de página), sus resultados alimentan `store.setResults(...)`, preservando el requisito "actualizar el estado conservado".

*Alternativa considerada:* eliminar el store y renderizar directamente el valor del recurso — descartada: el recurso re-dispararía el fetch al remontar el componente, rompiendo el requisito de restore sin re-fetch.

### D4. `RaidsComponent`: señal local como fuente de verdad del render; el recurso solo aporta el fetch

El valor de `httpResource` es de solo lectura y la lista de raids se muta vía SSE y polling. Decisión: una señal local `raids` es la única fuente de verdad para el template; se actualiza (a) con el valor resuelto del recurso y (b) con los eventos SSE. El polling dispara `resource.reload()`. Así se colapsa la triplet `loading`/`error`/`raids` sin romper "los eventos del stream SSE siguen actualizando la lista visible sin recargar la pantalla".

*Alternativa A:* mantener el `subscribe` manual de raids (ya bien limpiado) — descartada por inconsistencia con la migración del punto 7.
*Alternativa B:* store `withEntities` para raids — aplazado al punto 9 (change aparte); este change no amplía alcance.

### D5. Los servicios siguen devolviendo el shape de Spring `Page` (decisión explícita)

`GymPageResponse`, `RaidPage` y `PokemonPageResponse` ya tipan `content`/`totalPages`/`totalElements`/`pageNumber`/`pageSize` y se pasan directamente a los componentes, sin mapeo de DTO. Racional: full-stack mismo equipo; una capa de mapeo añadiría boilerplate sin beneficio actual, y las interfaces tipadas actúan como contrato — un cambio del shape del backend lo detecta TypeScript. Queda documentada como decisión consciente (cierra la segunda parte del punto 7).

### D6. Props inyectadas de `GymsComponent` a `private readonly`

`gymsService`, `gymSelection` y `router` no se usan en el template: pasan a `private readonly` (alineadas con `store`, que ya lo es). Higiene de encapsulación del punto 8, sin impacto observable.

## Risks / Trade-offs

- **[Doble fuente de verdad en raids (señal local + recurso)]** → La señal local es la única fuente de render; el recurso solo la alimenta. Se prueba con los escenarios SSE existentes (raid creada, confirmación, borrado).
- **[Restore de gyms vs fetch automático al montar]** → Request condicional (D3); test específico del escenario "restaurar sin re-fetch".
- **[Regresiones en flujos existentes (búsqueda, paginación, SSE)]** → Actualizar los specs de los tres componentes y verificar manualmente los cuatro flujos tras la migración.
- **[Cambio sutil de debounce (abort vs `clearTimeout`)]** → Es una mejora (cancela la petición en vuelo); cubierta por el test de race condition de la búsqueda de Pokémon.
- **[Curva de `httpResource` para el equipo]** → Superficie pequeña (`value`/`isLoading`/`error`/`reload`); decisiones quedan documentadas aquí.