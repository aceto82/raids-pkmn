# Tasks

## 1. Línea base

- [x] 1.1 Ejecutar la suite de tests del frontend (`pnpm test` en `frontend/`) y registrar la línea base antes de migrar; documentar fallos preexistentes si los hubiera. Verificación: salida de `pnpm test` verde (o fallos de base documentados).

## 2. PokemonSearchComponent (residuo del punto 7)

- [x] 2.1 Migrar la búsqueda a `httpResource()`: señal `term` debounced con `valueChanges.pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed())` + request condicional (D1/D2); eliminar la triplet manual `search`/`pokemonOptions`/`loading`/`error` y el `subscribe` manual; cubrir también la petición de detalle al seleccionar (`getPokemon`). Verificación: `pokemon-search.component.spec.ts` actualizado y verde — resultados, estado vacío, estado de error, race condition (solo cuenta la última consulta) y limpieza al destruir (sin emisiones posteriores a la destrucción), requisitos ya existentes en la spec `frontend`.

## 3. GymsComponent (puntos 7 y 8)

- [x] 3.1 Pasar las props inyectadas `gymsService`, `gymSelection` y `router` a `private readonly` (no se usan en el template; D6). Verificación: `pnpm lint` y `pnpm build` verdes.
- [x] 3.2 Migrar el fetch del listado a `httpResource()`: eliminar `searchTimer`/`setTimeout` y el debounce manual, reemplazándolo por la señal de término debounced (D2); request condicional que devuelve `undefined` cuando `hasCache()` para que el restore no re-dispare el fetch (D3); los resultados del recurso alimentan `store.setResults(...)`. Verificación: `gyms.component.spec.ts` actualizado y verde — búsqueda con debounce, paginación, restore sin re-fetch y actualización del estado conservado al cambiar búsqueda/página (requisitos existentes de la spec `frontend`).
- [x] 3.3 Cubrir el requisito nuevo del delta (`specs/frontend/spec.md`): limpieza al destruir del estado async del listado. Verificación: los dos escenarios del requisito pasan con `pnpm test` — navegación durante búsqueda debounced pendiente (sin petición huérfana) y respuesta en vuelo descartada al abandonar el listado.

## 4. RaidsComponent (punto 7 + D4)

- [x] 4.1 Migrar el fetch paginado a `httpResource()` indexado por `page`; la señal local `raids` pasa a ser la única fuente de verdad del render; eliminar la triplet `loading`/`error`/`raids` y el `subscribe` manual. Verificación: `raids.component.spec.ts` actualizado y verde — listado y paginación.
- [x] 4.2 Integrar SSE y polling con el nuevo modelo: los eventos de `onRealtimeEvent` escriben en la señal local; el polling dispara `resource.reload()`; mantener la limpieza de `ngOnDestroy` (D4). Verificación: escenarios SSE del spec verde con `pnpm test` — raid creada/confirmada/borrada actualiza la lista sin recargar, resync tras reconexión y sin timers/suscripciones tras destruir.

## 5. Verificación de integración

- [x] 5.1 Suite completa y calidad: `pnpm test`, `pnpm lint` y `pnpm format:check` en `frontend/`. Verificación: los tres comandos terminan en verde.
- [x] 5.2 Verificación manual E2E de los cuatro flujos afectados: búsqueda de gimnasios, paginación del listado, listado de raids con SSE y búsqueda de Pokémon. Pedir al usuario el usuario y la contraseña de pruebas con los que autenticarse (no usar credenciales del repositorio). Verificación: los cuatro flujos se comportan igual que antes de la migración.

## 6. Follow-up de consistencia (auditoría post-migración)

- [x] 6.1 Eliminar `GymsService.getGym`: código muerto sin llamadores en producción ni en specs; su eliminación deja a `GymsService` completamente basado en descriptores. Verificación: `pnpm build` y `pnpm lint` verdes y sin referencias a `getGym` en `src/app`.
- [x] 6.2 Migrar la carga de niveles de `GymComponent` a `httpResource()`: `LevelService.getLevelsRequest()` devuelve el descriptor de petición y el componente elimina el `subscribe` manual (cuya suscripción sobrevivía a la destrucción del componente). Verificación: `gym.component.spec.ts` y `level.service.spec.ts` actualizados y verdes — niveles cargados en el selector y sin petición huérfana al destruir.
- [x] 6.3 Alinear `proposal.md` con el alcance real: reflejar `GymComponent`/`LevelService`/`GymsService` en "What Changes" e "Impact". Verificación: el proposal describe los archivos modificados por el change.

## Workflow follow-up

- Archivar el change cuando se satisfagan los requisitos de revisión del proyecto (`openspec archive` / `opsx archive`).
- Verificar el resultado archivado (specs sincronizadas y change fuera de `openspec/changes/`).