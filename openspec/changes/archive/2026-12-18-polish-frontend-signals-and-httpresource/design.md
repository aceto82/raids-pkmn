# Design

## Context

Verificado sobre el código actual (post `extract-frontend-subcomponents`):

- `RaidCardComponent` ya usa `computed` para `bossTint` y `panelColor`, pero `spriteUrl()` (`raid-card.component.ts:345`) sigue siendo un método invocado en el template (`@if (spriteUrl(); as src)`), por lo que llama a `DomSanitizer.bypassSecurityTrustResourceUrl` en cada ciclo de change detection.
- `GymComponent.typeIcon(type)` (`gym.component.ts:185-186`) se invoca por ítem en el `@for` de `gym.component.html:44`. Es una concatenación de string trivial; el hallazgo original del informe (luminancia por ítem por render) ya no aplica porque `TypePillComponent` memoiza con `computed`.
- `PokemonSearchComponent` ya gestiona la race condition con `switchMap` + `takeUntilDestroyed` + `catchError`, pero mantiene a mano la triplete `loading`/`error`/`pokemonOptions` y el pipe completo.
- `RaidsComponent` y `GymsComponent` quedan fuera: su estado está acoplado a SSE (upsert optimista con rollback) y al caché del `GymsListStore` entre navegaciones, casos que `httpResource` no modela bien.

## Goals / Non-Goals

**Goals:**
- Eliminar las últimas llamadas a métodos costosos en templates dentro de ciclos de render.
- Determinar con evidencia si `httpResource` mejora `PokemonSearchComponent` sin perder behaviors actuales (debounce 300 ms, empty state, manejo de error, cancelación).

**Non-Goals:**
- No cambiar comportamiento observable de la UI ni de las peticiones.
- No migrar `RaidsComponent` ni `GymsComponent` a `httpResource`.
- No tocar el `searchTimer` de `GymsComponent` (hallazgo 8 del informe).

## Decisions

1. **`spriteUrl` → `computed`**: `computed` sobre `raid()` memoiza por identidad de la raid; el sanitizer solo se ejecuta cuando cambia la raid, igual que `bossTint`/`panelColor`. Alternativa descartada: precomputar en el caller — rompería la encapsulación del componente presentacional.
2. **`typeIcon` → `computed` con input de tipos, o mantener método**: dado que el costo es una concatenación de string y el `@for` itera sobre los tipos del jefe ya visible, la opción mínima es reemplazarlo por un `computed` que resuelva la URL del primer tipo (el watermark del header es de un solo tipo: `p.types[0]`); si el template lo necesitara por múltiples tipos, un pipe puro es suficiente. Alternativa descartada: pipe memoizado global — introduce infraestructura para un caso de uso único.
3. **`PokemonSearchComponent`: migrar a `httpResource` solo si el spec sigue cubriendo el comportamiento**. `httpResource` con el término como signal (debounce aplicado sobre el control antes de setear el término) colapsaría el pipe y la triplete signals, y daría `isLoading`/`error`/`value` derivados. Decisión gateada: si la migración exige workarounds (p. ej. para el reset al seleccionar opción o el empty state inicial), se mantiene el código actual y se documenta. Alternativa descartada: migrar sin gatear — arriesga regresiones sutiles en un componente ya corregido y testeado.

   **Desenlace (implementación): gate activado, se mantiene el pipe RxJS actual.** La API de `httpResource` en la versión instalada de Angular 22 (`@angular/common` 22, verificado en `node_modules/@angular/common/types/http.d.ts`) **no tiene opción `loader`**: el `request` debe devolver un `HttpResourceRequest` (configuración declarativa de `HttpClient`) y las options solo admiten `parse`/`defaultValue`/`injector`/`equal`/`debugName`. Usarlo obligaría al componente a construir la URL y los params por su cuenta, duplicando el conocimiento de `PokemonsService` (endpoint, página, tamaño) o fragmentando la API del servicio, y el spec pasaría de mockear el servicio a `HttpTestingController` (reescritura amplia). Eso es exactamente el workaround que esta decisión excluye: el beneficio (colapsar ~20 líneas de pipe) no justifica acoplar el componente a la capa HTTP. El código actual ya cumple las buenas prácticas aplicables (`switchMap` para latest-only, `catchError` dentro del `switchMap`, `takeUntilDestroyed`, debounce + `distinctUntilChanged`).

## Risks / Trade-offs

- [Regresión en `pokemon-search` al migrar a `httpResource`] → riesgo materializado: el gate de la decisión 3 se activó (sin `loader` en la API instalada) y se mantuvo el código actual sin cambios; cero riesgo de regresión en ese componente.
- [`computed` de `spriteUrl` recalcula al cambiar cualquier campo de la raid] → impacto despreciable frente a ejecutar el sanitizer por ciclo de CD; la identidad de las raids del listado solo cambia en eventos SSE relevantes.
- [Alcance ambiguo de "valorar httpResource"] → la decisión 3 deja explícito el criterio de aceptación (spec en verde + código más simple) para no abrir un debate sin fin durante la implementación.