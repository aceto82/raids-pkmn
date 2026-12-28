# Tasks

## 1. CurrentUserService y adminGuard

- [x] 1.1 Migrar `CurrentUserService` a `httpResource` + `computed` (`user`, `username`, `roles`, `isAdmin`, `loading`) con `ready` derivado del status del recurso; eliminar el `Promise` `loaded`, el `subscribe` y el `catchError`. Verificación: `current-user.service.spec.ts` pasa con el nuevo patrón y sin referencias a `loaded`.
- [x] 1.2 Actualizar `adminGuard` para esperar `firstValueFrom(toObservable(ready).pipe(filter(Boolean)))` y decidir con `isAdmin()`. Verificación: `admin-guard.spec.ts` pasa mockeando `ready`/`isAdmin`.

## 2. ThemeService con persistencia

- [x] 2.1 Persistir la elección en `localStorage` (clave `raids-pkmn-theme`): inicial = guardada válida ?? `prefers-color-scheme` ?? `light`; `toggle()`/`set()` escriben la clave. Verificación: tests de `theme.service.spec.ts` cubren restauración tras recarga y `localStorage` no disponible.
- [x] 2.2 Escuchar `prefers-color-scheme` solo sin elección guardada y desuscribir al destruir el servicio; mover la aplicación del tema a un `effect()` sobre `theme`. Verificación: tests cubren «sigue al sistema sin guardada» y «guardada prevalece sobre el sistema».

## 3. Clipboard honesto

- [x] 3.1 En `RaidCardComponent.copy()` y `GymCardComponent.copyCoordinates()`, mostrar el snackbar de éxito solo si `Clipboard.copy()` devuelve `true` y un aviso de error si devuelve `false`. Verificación: tests de ambas tarjetas pasan con mocks `mockReturnValue(true)` y un test de fallo por tarjeta.

## 4. PokemonSearch tipado

- [x] 4.1 Tipar `searchControl` como `FormControl<string | PokemonSummary | null>`, eliminar la señal `search` y hacer que el template lea el término debounced. Verificación: `pokemon-search.component.spec.ts` pasa y el template ya no referencia `search()`.

## 5. Endurecimiento de formularios y código muerto

- [x] 5.1 En `GymFormComponent.onSubmit`, eliminar `?? 0` y `editId()!` (early-return ante coordenadas `null` y captura del id en constante); proteger `useMyLocation()` con un guard de petición en vuelo. Verificación: `gym-form.component.spec.ts` pasa.
- [x] 5.2 En `RaidFormComponent`, corregir el selector a `app-raid-form`, inicializar `gym` en el inicializador de campo y añadir `takeUntilDestroyed` al `subscribe` de `createRaid`. Verificación: `raid-form.component.spec.ts` pasa.
- [x] 5.3 Eliminar `GymSelectionService.clear()`. Verificación: `grep -rn "\.clear()" frontend/src/app/features/gyms` no devuelve usos y `gym-selection.service.spec.ts` pasa.

## 6. Verificación

- [x] 6.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que queden en verde. Verificación: ambos comandos terminan sin errores.
- [x] 6.2 Ejecutar `pnpm test` en `frontend/` y verificar que toda la suite pasa. Verificación: 0 fallos.
- [x] 6.3 Ejecutar `openspec validate modernize-pre-signal-patterns` y verificar que el change es válido. Verificación: la validación pasa sin errores.
