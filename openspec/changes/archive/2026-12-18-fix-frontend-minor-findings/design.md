# Design

## Context

La motivación está en `proposal.md` (Why). Estado actual verificado el 2026-12-18:

- La lógica de bbox OSM (`delta = 0.005` + URL `export/embed.html`) está duplicada literalmente en `gym.component.ts` (`mapUrl`) y `raid-map-modal.component.ts` (`mapUrl`). `format.service.ts` ya contiene `buildMapUrl(gym)` (enlace OSM para el texto compartido), usado en la línea "Mapa:" del texto.
- `gyms.component.ts` declara `@ViewChild('searchInput', { static: true })`; solo se consume en el handler `@HostListener` del atajo Ctrl/⌘+K (`focus()`), nunca en el template.
- `auth.interceptor.ts` guarda la navegación a login en una variable de módulo privada (`navigateToLogin`, default `window.location.href`); `setNavigateToLogin` la sobrescribe y no hay forma de restaurar el default.
- Los servicios HTTP (`GymsService`, `PokemonsService`) exponen descriptores `HttpResourceRequest` (patrón `httpResource` del change `migrate-async-state-to-resource`); las unidades sin spec son funcionales y pequeñas (`gymSelectedGuard`, `credentialsInterceptor`, `GymSelectionService`, `ThemeService`, `AppComponent`).
- Restricción del proyecto: antes de implementar, revisar los skills de Angular/buenas prácticas (`.agents/skills/`); frontend con Prettier (`printWidth: 100`, `singleQuote`) y ESLint en verde antes de commitear.

## Goals / Non-Goals

**Goals:**

- Eliminar la duplicación de la lógica de mapa OSM y de los archivos muertos.
- Alinear las prácticas del código con las convenciones Angular 22 (signal queries, `import type`).
- Dejar la suite de tests sin fugas globales y con cobertura de las unidades críticas sin spec.
- Cero cambios de comportamiento observable: todo lo demás debe ser verificable como equivalente.

**Non-Goals:**

- No se habilita `verbatimModuleSyntax` (cambio más amplio; solo se aplica `import type` manualmente).
- No se toca backend, API, dependencias ni `tsconfig.json` (el punto P9 del informe resultó erróneo: `experimentalDecorators` y `useDefineForClassFields: false` siguen requeridos por Angular 22).
- No se reescriben componentes ni se cambia la UX del badge ⌘/Ctrl.

## Decisions

### D1 — Helper de mapa en `format.service.ts`, junto a `buildMapUrl`

Se añade `buildOsmEmbedUrl(latitude: number, longitude: number): string` en `format.service.ts`, al lado de `buildMapUrl` existente; ambos componentes pasan a importarlo y borran su lógica local.

- **Por qué**: mantiene todo el conocimiento de URLs OSM en un único archivo (precedente: `buildMapUrl` ya está ahí), diff mínimo y los specs de `format.service` ya cubren helpers puros del mismo estilo.
- **Alternativa considerada**: módulo dedicado `util/osm-map.ts` que recoja también `buildMapUrl`. Más limpio en papel, pero obliga a mover código existente y tocar `format.service.spec.ts`; beneficio marginal para dos llamadas.

### D2 — `viewChild()` signal query en `gyms.component.ts`

Sustituir `@ViewChild('searchInput', { static: true })` por `private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput')`.

- **Por qué**: convención Angular 22; las signal queries se actualizan solas (no requieren `static`). El único consumidor es el handler del atajo de teclado, que se ejecuta después del primer cycle de change detection, así que no hay regresión de timing. Se pasa a `private` porque solo se usa internamente.
- **Alternativa considerada**: mantener `@ViewChild`. Funciona, pero contradice la dirección del codebase (señales por todas partes) y es justo lo que señaló el informe.

### D3 — `import type` manual, sin `verbatimModuleSyntax`

Cambiar a `import type { ... }` las importaciones que solo aportan tipos/interfaces (`Gym`, `Level`, `Pokemon`, `Raid`, `GymColor`, etc.), dejando las importaciones de valores (constantes, funciones, decorados) como están.

- **Por qué**: el informe pide `import type`; habilitar `verbatimModuleSyntax` sería un cambio de configuración más amplia que puede romper imports mixtos tipo-y-valor en un solo golpe. Queda como open question.
- **Alternativa considerada**: `verbatimModuleSyntax: true` + fix en cascada. Rechazada para este change por blast radius.

### D4 — Restaurar la navegación default con `resetNavigateToLogin()`

Añadir en `auth.interceptor.ts` una función exportada `resetNavigateToLogin()` que restaura el default (`window.location.href`), y llamarla en `afterEach` de `auth.interceptor.spec.ts`.

- **Por qué**: la variable `navigateToLogin` es privada del módulo; el spec no puede guardar/restaurar lo que no puede leer. Una función de reset explícita es la API mínima y clara.
- **Alternativas consideradas**: (a) que `setNavigateToLogin` devuelva la función anterior — también válido, pero cambia la firma de una API existente; (b) spy de `window.location` — más frágil. Se elige el reset explícito.

### D5 — Limpieza de `as never` selectiva

Eliminar los `as never` innecesarios de `gym.component.spec.ts` (los objetos que ya encajan exacto con su interfaz, p. ej. el `Pokemon` passed a `onPokemonSelected`). Los casts intencionales para probar validadores (`setValue('abc' ...)`) se conservan, pero anotados con comentario o expresados como `as unknown as number` para que la violación sea explícita y legible.

- **Por qué**: el problema del informe era el abuso (mentir sobre tipos que sí encajan), no todo cast.

### D6 — Specs nuevos siguiendo los patrones existentes

- `gym-selected.guard.spec.ts`: `TestBed` con `Router` y `GymSelectionService` mockeados; cubrir las dos ramas (sin gimnasio → `navigate(['/'])`; con gimnasio → `true`). Es la crítica (protege `/formato`).
- `credentials.interceptor.spec.ts`: llamada directa al interceptor con un `next` falso; asserted que la petición clonada lleva `withCredentials: true`.
- `gyms.service.spec.ts` y `pokemons.service.spec.ts`: como solo construyen descriptores `HttpResourceRequest`, se testean como funciones puras (url + params), sin `HttpTestingController`.
- `gym-selection.service.spec.ts`: comportamiento de la signal (`select`/`clear`).
- `theme.service.spec.ts`: tema inicial desde `prefers-color-scheme` (mock de `matchMedia`), `toggle`/`set` y aplicación de `color-scheme` en `document.documentElement`.
- `app.component.spec.ts`: render de header + `router-outlet` (componente trivial; `RaidRealtimeService` se mockea para no abrir EventSource).

- **Por qué**: replicar los patrones ya establecidos (`HttpTestingController` donde haya HTTP real, mocks de servicios con `useValue`, nombres de test en español describiendo comportamiento).

### D7 — Detección de plataforma con fallback (cosmético)

En `gyms.component.ts`, decidir el badge con `navigator.userAgentData?.platform === 'macOS'` y fallback al regex actual sobre `navigator.userAgent` (Safari/Firefox no exponen `userAgentData`).

- **Por qué**: el informe lo marca cosmético; la solución debe ser de una línea y sin riesgo. Se mantiene el comportamiento visible idéntico (⌘ en Mac, Ctrl en resto).

## Risks / Trade-offs

- **[Timing de la signal query]** `viewChild()` devuelve `undefined` hasta el primer CD → el handler ya usa `?.nativeElement`, sin regresión; se verifica con el spec existente de `gyms.component`.
- **[Borrar `theme-light.scss`/`main.css`]** si algo los referenciara dinámicamente → verificado: no están en `angular.json` ni importados por `theme.scss`/cualquier `.scss`; `pnpm build` en verde lo confirma.
- **[Specs nuevos destapan bugs reales]** (p. ej. en el guard o el interceptor) → si aparece un bug de comportamiento, se corrige dentro del change o se reporta; no se amplía el alcance silenciosamente.
- **[`import type` en imports mixtos]** un mismo import puede traer tipo y valor → solo se convierte lo que es 100% tipo; el build (`pnpm build`) lo verifica.
- **[Trade-off D3]** `import type` manual no queda reforzado por el compilador → aceptado; `verbatimModuleSyntax` queda como follow-up posible.

## Migration Plan

No aplica: cambio solo-frontend sin datos ni API. Verificación: `pnpm test`, `pnpm lint`, `pnpm format:check` y `pnpm build` en verde. Rollback: revert del commit.

## Open Questions

- ¿Merece la pena habilitar `verbatimModuleSyntax` en un change posterior para reforzar `import type`? No bloquea nada de este change.
