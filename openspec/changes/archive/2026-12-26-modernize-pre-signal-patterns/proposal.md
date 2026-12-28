# Proposal

## Why

La sección «Servicios con patrones anteriores a signals» del informe de revisión frontend de 2026-12-26 agrupa siete restos de la época pre-signals: un `Promise` manual y un `subscribe` sin `takeUntilDestroyed` en `CurrentUserService`, un tema que no persiste ni sigue al sistema, confirmaciones de copiado optimistas que mienten cuando el portapapeles falla, y varios tipos/fragilidades de borde (`FormControl<string>` que recibe objetos, `?? 0`, `editId()!`, selector erróneo, código muerto). Ninguno rompe la app hoy, pero cada uno es una trampa para el siguiente cambio. Este change los moderniza de una vez, con la única decisión de comportamiento nueva acordada: el tema elegido por el usuario persiste y, sin elección guardada, sigue a `prefers-color-scheme`.

## What Changes

- `CurrentUserService` se migra a `httpResource` + `computed` (se eliminan el `Promise` manual `loaded` y el `subscribe` del constructor); `adminGuard` espera a un `ready` derivado del status del recurso en vez de `loaded`.
- `ThemeService` persiste la elección en `localStorage` y escucha `prefers-color-scheme` mientras no haya elección guardada; `set()` se conserva como API interna (la usa `toggle()`).
- `raid-card` y `gym-card` comprueban el booleano de `Clipboard.copy()` antes de mostrar el snackbar de éxito; ante fallo se muestra un aviso de error en su lugar.
- `PokemonSearchComponent` tipa el control como `FormControl<string | PokemonSummary | null>` y elimina la señal `search` redundante (el template pasa a leer el término debounced).
- `GymFormComponent` elimina el `?? 0` y el `editId()!` (captura el id en una constante tras el guard) y protege `useMyLocation()` con un guard de petición en vuelo.
- `RaidFormComponent` corrige el selector a `app-raid-form`, inicializa `gym` desde el inicializador de campo y usa `takeUntilDestroyed` en el `subscribe` de `createRaid`.
- Se elimina el código muerto `GymSelectionService.clear()`.

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `frontend`: el requisito «Tema oscuro» pasa a exigir persistencia de la elección y seguimiento de `prefers-color-scheme` cuando no hay elección guardada. El resto de cambios no altera comportamiento observable y no requiere delta.

## Impact

- Solo frontend: `core/http/current-user.service.ts`, `core/theme/theme.service.ts`, `features/gyms/admin-guard.ts`, `features/raids/raid-card`, `features/gyms/gym-card`, `features/pokemons/pokemon-search`, `features/gyms/gym-form`, `features/raid-form`, `features/gyms/gym-selection.service.ts` y sus specs.
- Sin cambios de API, backend, dependencias ni de los quality gates (`pnpm lint`, `pnpm format:check`, `pnpm test` deben seguir en verde).
