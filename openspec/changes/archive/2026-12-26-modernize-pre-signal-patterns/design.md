# Design

## Context

Siete restos pre-signals verificados en el código (ver propuesta). Restricciones: la app es zoneless con `httpResource` como mecanismo de estado de servidor (AGENTS.md); `adminGuard` es `CanActivateFn` async; los tests son Vitest con mocks `vi.fn()` para `Clipboard`; `ThemeService` aplica el tema vía `color-scheme` + `data-theme` en `documentElement` (paletas `light-dark()` de Material M3).

## Goals / Non-Goals

**Goals:**

- Eliminar los patrones pre-signals sin cambiar comportamiento, salvo la persistencia del tema (decisión acordada).
- Dejar cada servicio/componente en el patrón que AGENTS.md prescribe para el resto del código.

**Non-Goals:**

- Cambios visuales, de API o de backend; reescribir `ThemeService` sobre un store; migrar el resto de `subscribe` del frontend fuera de este alcance.

## Decisions

### Decisión 1: `CurrentUserService` con `httpResource` y `ready` derivado

`httpResource` se crea en el constructor del servicio (`@Injectable` corre en contexto de inyección) y expone `user`/`loading` como `computed` sobre el recurso. Un `computed ready` (status distinto de `loading`/`idle`) sustituye a `loaded`: `adminGuard` espera con `firstValueFrom(toObservable(ready).pipe(filter(Boolean)))` y luego decide con `isAdmin()`. Se descartó el guard síncrono (redirigiría a un admin que navega antes de que `/me` resuelva) y mantener el `Promise` (no resuelve el hallazgo). El `catchError` desaparece: `httpResource` ya expone el error en `status()` y `user` queda `undefined` ante fallo, igual que hoy.

### Decisión 2: persistencia del tema en `localStorage`

Clave única `raids-pkmn-theme` con valores `light`/`dark`. Inicial: guardada válida ?? `prefers-color-scheme` ?? `light`. `toggle()` y `set()` escriben la clave; un listener de `matchMedia('(prefers-color-scheme: dark)')` solo aplica el tema cuando no hay clave guardada (y se desuscribe al destruir el servicio, vía `DestroyRef`/`takeUntilDestroyed` o `removeEventListener` en `ngOnDestroy`). La aplicación del tema se mueve de `apply()` en el constructor a un `effect()` sobre la señal `theme` (side-effect legítimo: muta el DOM), lo que elimina el `apply()` manual de `toggle()`/`set()`. Ante `localStorage` no disponible (modo privado), la app sigue funcionando en memoria.

### Decisión 3: clipboard honesto

`Clipboard.copy()` devuelve `boolean`; las tarjetas solo muestran el snackbar de éxito si es `true`, y un aviso de error («No se pudo copiar…») si es `false`. Los tests actuales mockean `copy` con `vi.fn()` (retorna `undefined`, que sería falso) → los mocks de éxito pasan a `mockReturnValue(true)` y se añade un test de fallo por tarjeta.

### Decisión 4: `PokemonSearch` con control tipado

`searchControl: FormControl<string | PokemonSummary | null>`; `valueChanges` produce el término como `typeof value === 'string' ? value : ''` y alimenta directamente `term`. La señal `search` se elimina y el template lee `term()` (público). `onOptionSelected` no cambia: el detalle se pide por `detailId`.

### Decisión 5: endurecimiento de formularios sin cambio de validación

`GymForm.onSubmit`: tras el guard `invalid`, las coordenadas se extraen con early-return si son `null` (en vez de `?? 0`) y `editId()` se captura en `const id` antes de `updateGym(id, …)`. `useMyLocation` gana un flag en vuelo que ignora llamadas solapadas. `RaidForm`: selector `app-raid-form`, `gym` inicializado en el inicializador de campo desde `gymSelection.selectedGym()` (declarado antes en la clase) y `takeUntilDestroyed(this.destroyRef)` en el `subscribe` de `createRaid` (se inyecta `DestroyRef`).

### Decisión 6: código muerto

Se elimina `GymSelectionService.clear()` (sin llamantes). `ThemeService.set()` se conserva: pasa a ser el punto único de escritura usado por `toggle()` y la persistencia.

## Risks / Trade-offs

- [El guard espera en `toObservable(ready)` y `ready` nunca se vuelve `true` si el recurso queda en `idle`] → Mitigación: `ready` se define como `status() !== 'loading' && status() !== 'idle'` solo tras la primera carga; los tests de `admin-guard` mockean `ready`/`isAdmin` como el resto de guards del repo.
- [El listener de `prefers-color-scheme` aplica el tema tras una elección guardada] → Mitigación: el listener comprueba la clave guardada en cada evento; un test cubre el escenario «elección guardada prevalece».
- [Cambiar el selector `app-gym` rompe un uso oculto] → Verificado: ningún template usa `<app-gym>`; el componente se carga por ruta.
- [Los mocks de clipboard con `undefined` convierten tests de éxito en fallos] → Mitigación: la tarea de clipboard incluye actualizar los mocks y añadir el test de fallo; `pnpm test` en verde es criterio de aceptación.
