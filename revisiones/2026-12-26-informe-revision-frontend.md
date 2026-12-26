# Informe de revisión frontend — 2026-12-26

Revisión **únicamente de `frontend/`** (sin tocar backend, E2E ni documentación),
centrada en deuda técnica, artefactos por refactorizar, posibles errores y buenas
prácticas, siguiendo las convenciones de `AGENTS.md` y los skills del repo
(`angular-best-practices`, `angular-best-practices-signalstore`,
`angular-best-practices-material`).

**Alcance y método:** inspección estática del código (arquitectura, stores,
servicios, componentes, templates, estilos, tests y configuración) más ejecución
de los quality gates del frontend. No se modificó ningún archivo durante la
revisión.

## Quality gates (verificados el 2026-12-26)

| Comprobación | Resultado |
|---|---|
| `pnpm lint` | ✅ Verde |
| `pnpm format:check` | ✅ Verde |
| `pnpm test` (Karma/ChromeHeadless) | ✅ **329 tests, 0 fallos** (requirió `CHROME_BIN=/usr/bin/chromium`; sin él, el launcher no encuentra el binario) |
| `pnpm build` (producción) | ✅ Verde, con 2 warnings: `raid-card` excede el budget de estilos de componente (3,06 kB vs 3,00 kB) y `leaflet` no es ESM |

## Estado general

La base es **madura y coherente**: zoneless, `ChangeDetectionStrategy.OnPush` en
todos los componentes, signals/`httpResource` en lugar de RxJS para el estado de
servidor, stores `@ngrx/signals` con `withEntities`, rutas lazy
(`loadComponent`/`loadChildren`), TypeScript `strict` + `strictTemplates`, imports
cruzados con aliases (`@app/`, `@core/`, `@features/`, `@shared/`, `@env/`) sin
relativos `../`, y templates con control flow nativo (`@if`/`@for` con `track`).

La deuda encontrada es mayormente de **mantenibilidad y casos borde**, no
estructural: duplicación entre los dos listados (gimnasios/raids) y entre los dos
mapas Leaflet, limpieza de suscripciones/timers en un puñado de componentes, y
accesibilidad de tarjetas clicables. No se detectaron `TODO`/`FIXME`/`HACK` ni
`any` en el código de producción.

---

## P1 — Corregir pronto

### 1. `GymMapPickerComponent` no destruye el mapa Leaflet

`features/gyms/gym-form/gym-map-picker.component.ts`: el componente no implementa
`ngOnDestroy`, así que el mapa Leaflet y sus listeners (`click`, `dragend`) nunca
se liberan al navegar. `NearbyGymsMapComponent` sí hace `map?.remove()` en
`ngOnDestroy` — aplicar el mismo patrón (guardar la instancia y hacer `remove()`
al destruir).

### 2. Suscripciones manuales sin `takeUntilDestroyed` en `RaidsComponent`

`features/raids/raids.component.ts` usa un `Subscription` manual para
`fromEvent(document, 'visibilitychange')` y suscribe directamente en
`toggleConfirm` y `deleteRaid`. Si el componente se destruye con una petición de
confirmación/borrado en vuelo, `pendingToggles` no se limpia y el store/snackbar
se actualizan tras la destrucción. Migrar a `takeUntilDestroyed(this.destroyRef)`
(como ya hacen `gyms`, `pokemon-search` y `raid-realtime`). Además, `deleteRaid`
no tiene guard contra doble clic (a diferencia de `toggleConfirm`).

### 3. Admin y Mis gimnasios no tratan el estado de error

`features/gyms/admin-gyms/admin-gyms.component.html` y
`features/gyms/my-gyms/my-gyms.component.html` solo contemplan `isLoading` y lista
vacía. Ante un fallo de la petición caen en el `@else` con lista vacía (y
`gyms.value()` puede lanzar en estado de error, según el propio comentario de
otros componentes del repo). Añadir una rama `gyms.error()` con
`ListStateComponent` variant `error`.

### 4. `GymFormComponent`: timer de geocodificación sin limpieza

`features/gyms/gym-form/gym-form.component.ts:55, 107-116`:
`geocodeTimer` no se limpia al destruir el componente y el `await
reverseGeocode(...)` puede hacer `patchValue` tras navegar. Falta `OnDestroy` o
`DestroyRef` + guard de destrucción antes de aplicar el resultado.

### 5. `RaidRealtimeService`: sonda de sesión sin guard de concurrencia

`core/realtime/raid-realtime.service.ts`: `probeSession()` no marca "sonda en
curso", así que varios `onerror` consecutivos dispararían fetches de sesión y
`scheduleReconnect` duplicados. Añadir un flag `probing`. Además, `events` y
`resync` son `Subject` públicos: cualquier consumidor podría hacer `.next()`.
Exponerlos como `Observable` con `asObservable()`.

---

## P2 — Refactorización y deuda técnica

### Duplicación Raids ↔ Gyms (la mayor deuda)

- `nearbyBlocked`, `nearbyWarning` y `currentNearby()` son idénticos en
  `features/raids/raids.component.ts` y `features/gyms/gyms.component.ts`; igual
  `cities`/`citiesError` (recurso de ciudades con el mismo guard de `error()`).
  Extraer un helper/computed compartido (p. ej. en `LocationStore` o un util
  `nearby-filter`).
- `PAGE_SIZE = 8` aparece en `raids.component.ts`, `gyms.component.ts` y como
  default en `gyms.service.ts`. Centralizar en una constante compartida.
- La construcción de `HttpParams` (página, ciudad vs. cercanía) está duplicada en
  `raids.service.ts` y `gyms.service.ts`. Extraer un helper de parámetros
  compartido.

### Duplicación Leaflet

`DEFAULT_CENTER` (7.1193, -73.1198), la configuración de `tileLayer` + atribución
y la factory de iconos desde `unpkg` están copiados en
`gym-form/gym-map-picker.component.ts` y `nearby-gyms-map/nearby-gyms-map.component.ts`.
Extraer `shared/leaflet.ts` con `DEFAULT_CENTER`, `loadLeaflet()`, `tileLayer`
compartido y `defaultIcon()`.

### Duplicación de color/etiqueta de tipo

`colorOf()` es idéntico en `raid-card/raid-card.component.ts` y
`raid-form/raid-form.component.ts`, y el cast
`POKEMON_TYPE_COLORS as Record<string, string>` se repite en `raid-card`,
`type-pill`, `format.service` y `raid-form`. Exportar helpers tipados
`pokemonTypeColor(type)` y `pokemonTypeLabel(type)` en
`shared/utils/pokemon-type-colors.ts` (el input ya es `string` porque los modelos
llegan como `string[]`).

### Templates/estilos inline crecidos

Contra la convención del repo de externalizar a `.html`/`.scss` cuando crecen:
`raid-card.component.ts` (511 líneas; **excede el budget de estilos de 3 kB por
62 bytes** — el warning del build), `gym-card`, `pager`, `list-state`,
`type-pill`, `raid-map-modal`, `gym-map-picker` y `nearby-gyms-map`. Mover a
archivos externos.

### `effect()` para sincronizar estado

`httpResource → store` en `raids`/`gyms`, emisión de detalle en
`pokemon-search` y `patchValue` en `gym-form` usan `effect()` para sincronizar
estado, que las buenas prácticas reservan a side-effects. Funciona y está
documentado con decisiones de diseño (D1–D5), pero valorar si los stores pueden
alimentarse desde un único lugar reactivo o dejar constancia de la excepción.

### Servicios con patrones anteriores a signals

- **`CurrentUserService`** (`core/http/current-user.service.ts`): constructor +
  `Promise` manual + `subscribe` sin `takeUntilDestroyed` (singleton, por eso no
  rompe). Migrar a `httpResource`/`resource` + computed; `adminGuard` dejaría de
  esperar `loaded`.
- **`ThemeService`** (`core/theme/theme.service.ts`): `apply()` en constructor,
  `set()` sin ningún consumidor y **sin persistencia** (ni `localStorage` ni
  listener de `prefers-color-scheme` tras el arranque). O persistir/preferir el
  sistema, o eliminar `set()`.
- **Clipboard optimista:** `clipboard.copy()` ignora su retorno booleano en
  `raid-card` y `gym-card` → muestra "copiado" aunque falle. Comprobar el
  resultado antes del snackbar.
- **`PokemonSearchComponent`:** `FormControl<string>` pero Material le inyecta el
  objeto seleccionado; el hack `typeof query === 'string'` y la señal `search`
  redundante delatan el tipo mal declarado. Tipar como
  `FormControl<string | PokemonSummary | null>` y eliminar `search`.
- **`GymFormComponent.onSubmit`:** `latitude ?? 0` enmascara inválidos (el guard
  `invalid` lo salva, pero es frágil) y hay un `editId()!` non-null assertion.
  `useMyLocation()` no tiene guard de petición en vuelo.
- **`RaidFormComponent`:** selector erróneo `app-gym` (debería ser
  `app-raid-form`); `subscribe` de `createRaid` sin `takeUntilDestroyed` (con
  `finalize` es inofensivo, pero inconsistente); señal `gym` inicializada en
  constructor en vez de inicializador de campo.
- **Código muerto:** `GymSelectionService.clear()` nunca se llama (y
  `ThemeService.set()` tampoco).

---

## Accesibilidad

- **`GymCardComponent`:** tarjeta clicable sin `tabindex`, `keydown` ni `role` —
  inaccesible por teclado. **`RaidCardComponent`** solo maneja `Enter` (falta
  `Space`) y no tiene `role="button"`.
- **`header.component.html`:** la marca es un `<div routerLink>` no enfocable.
  Convertir en `<a routerLink>` o `<button>`.
- Mapas con `role="application"` sin alternativa de teclado; no hay
  `prefers-reduced-motion` ni `:focus-visible` en todo `src/`; `frameborder="0"`
  obsoleto en los iframes de mapa.

---

## P3 — Buenas prácticas menores

- **Tests:** `gym-map-picker` es el único componente sin `.spec.ts`. Los specs de
  listados son muy grandes (`raids.component.spec.ts` 731 líneas) — valorar
  factories compartidas. No hay harnesses de Material ni tests de a11y (axe).
  `pnpm test` falla sin `CHROME_BIN` (no hay launcher `ChromeHeadless`
  configurado en `angular.json` ni script `test:ci`): en CI esto rompe.
- **`environment.prod.ts`:** `frontendUrl: ''` / `backendUrl: ''` siguen siendo
  placeholder (documentado, pero bloquea el despliegue).
- **Budgets laxos:** `initial` 1 MB warning / 2.5 MB error en `angular.json`.
- **Iconos de Leaflet desde `unpkg` CDN** en runtime, contra la decisión de
  auto-hospedar iconos del repo — servirlos desde `public/` sería coherente.
- Sin `providePreloadingStrategy` ni `@defer`: las rutas lazy están bien, pero
  pre-cargar `/raids` tras el login sería gratis.

---

## Lo que está bien (no tocar)

- `strict` + `strictTemplates`; `httpResource` con cancelación en vez de
  `subscribe` manual en la mayoría de los componentes.
- `withEntities` en `RaidListStore` y operaciones de entidad estandarizadas
  (confirmación optimista, SSE, rollback).
- Debounce con `takeUntilDestroyed` en gyms/pokemon-search; guard de sesión SSE
  con backoff acotado y sonda de 401 en `RaidRealtimeService`.
- `GymSelectionService` como señal compartida; `ListStateComponent` y
  `PagerComponent` compartidos entre listados; errores de `httpResource`
  protegidos consultando `status()` antes que `value()` en los listados
  principales.
