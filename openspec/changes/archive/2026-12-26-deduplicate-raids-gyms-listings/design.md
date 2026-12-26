# Design

## Context

`GymsComponent` y `RaidsComponent` ya consumen el mismo `LocationStore`
(signalStore root) para posición, radio y permiso, y aliasan sus señales
(`nearbyActive`, `radiusKm`, `radiusOptions`). Sin embargo, tres computeds
derivados de ese estado (`nearbyBlocked`, `nearbyWarning`, `currentNearby`)
están reimplementados idénticos en cada componente, el recurso de ciudades
`httpResource<string[]>` con su guard de `error()` está duplicado, y la
construcción de `HttpParams` con la regla «cercanía excluye ciudad» está
duplicada en `GymsService` y `RaidsService`. `PAGE_SIZE = 8` vive en tres
sitios. El comportamiento está especificado en la spec `frontend` (filtros de
cercanía, filtro por ciudad, paginación) y este cambio no lo altera: es una
refactorización interna (ver `proposal.md`).

## Goals / Non-Goals

**Goals:**

- Una única definición de la derivación de cercanía, del recurso de ciudades y
  de los parámetros de listado paginado.
- Preservar las señales públicas de ambos componentes (los templates no
  cambian) y las firmas de `listGymsRequest` / `listRaidsRequest`.
- Cobertura de tests equivalente o mayor: specs nuevos para los helpers y los
  computeds del store; los specs de componentes y servicios existentes pasan
  sin cambios de expectativas.

**Non-Goals:**

- Cambios de comportamiento, de textos de aviso, de tamaño de página o de
  exclusividad cercanía/ciudad.
- Unificar `listCitiesRequest` en un único servicio (ambos servicios siguen
  exponiéndolo; solo se deduplica el lado componente).
- Alinear el `DEFAULT_PAGE_SIZE` del backend (20) con el 8 del frontend: los
  listados siempre envían `size` explícito, así que no hay divergencia en la
  práctica.
- Otras duplicaciones del informe de revisión (Leaflet, colores de tipo,
  templates inline), fuera de este cambio.

## Decisions

### D1. Los computeds de cercanía viven en `LocationStore` (`withComputed`)

`nearbyBlocked`, `nearbyWarning` y `currentNearby` pasan a `withComputed` de
`LocationStore`, junto a `available`. Los componentes los aliasan como ya
hacen con `nearbyActive` / `radiusKm`:

```ts
readonly nearbyBlocked = this.location.nearbyBlocked;
readonly nearbyWarning = this.location.nearbyWarning;
```

- **Alternativa descartada:** util `shared/nearby-filter.ts` con funciones que
  reciben el store. Duplica el wiring en cada componente y rompe el patrón ya
  establecido de aliasar señales del store; además el estado ya vive ahí.
- **Alternativa descartada:** métodos en `withMethods`. `currentNearby` se lee
  dentro de la factory de `httpResource` en raids y de forma imperativa en los
  handlers de gyms; como `computed` es reactivo en ambos casos (leer una
  señal fuera de contexto reactivo sigue recomputando) y se comporta igual
  que `nearbyBlocked` / `nearbyWarning`.

### D2. `currentNearby` como señal `computed<NearbyFilter | null>`

La llamada `this.currentNearby()` pasa a `this.location.currentNearby()` en
todos los sitios (factory de `httpResource` de raids; inicialización de
`query`, debounce, `gotoPage`, `onCityChange`, `onNearbyToggle`,
`onRadiusChange` en gyms). El texto de `nearbyWarning` se conserva tal cual,
incluido el copy en español.

### D3. Helpers HTTP en `core/http/`, no en `shared/utils/`

`shared/utils/` es de funciones puras sin dependencias de Angular
(`leaflet.ts`, `geo-distance.ts`). Los dos helpers nuevos importan
`@angular/common/http`, así que van en `core/http/`:

- `core/http/list-params.ts`: exporta `PAGE_SIZE = 8` y
  `buildListParams({ page, size, search?, city?, nearby? })`, que construye el
  `HttpParams` con la regla actual: `page`/`size` siempre; `search` si viene;
  `lat`/`lng`/`radiusKm` si hay `nearby`, y solo en su ausencia `city`.
  `GymsService.listGymsRequest` usa `PAGE_SIZE` como default de `size` y ambos
  servicios delegan en el helper; sus firmas públicas no cambian.
- `core/http/cities-resource.ts`: factory `citiesResource(request)` que crea
  el `httpResource<string[]>` y devuelve `{ cities, citiesError }` con el
  mismo guard (`status() === 'error'` → lista vacía + flag). Debe invocarse
  en contexto de inyección (inicializador de campo del componente), como hoy.
  Cada componente sigue pasando su propio `service.listCitiesRequest`, así
  que los mocks de los specs no cambian.

### D4. Sin cambios en templates ni en specs de expectativas

Las señales públicas conservan nombre y tipo, por lo que `raids.component.html`
y `gyms.component.html` no se tocan y los specs de componentes/servicios no
necesitan nuevas expectativas. Los tests nuevos cubren: los tres computeds en
`location.store.spec.ts` (permiso denegado, no disponible, filtro inactivo
sin posición, filtro activo con posición), `buildListParams` (exclusividad
cercanía/ciudad, búsqueda, valores por defecto) y la factory de ciudades
(éxito y error).

## Risks / Trade-offs

- [Leer `currentNearby()` fuera de contexto reactivo en gyms no re-dispara
  fetch por sí solo] → Mitigación: los handlers ya hacen `query.set(...)` tras
  cada cambio de filtro; la señal solo aporta el valor actual, como hacía el
  método. El fetch sigue disparándose por `query`.
- [`citiesResource` fuera de contexto de inyección lanzaría] → Mitigación:
  invocarla solo en inicializadores de campo, igual que el `httpResource`
  actual; los specs existentes ejercen ese camino.
- [Un futuro cambio en un solo helper puede alterar dos pantallas] →
  Aceptado: es precisamente el objetivo (una sola fuente de verdad); los
  specs compartidos detectan regresiones en ambos listados.

## Migration Plan

Refactorización en un solo cambio, sin despliegue intermedio: extraer helpers
y computeds, migrar los cuatro consumidores, ejecutar `pnpm lint`,
`pnpm format:check` y `pnpm test`. Rollback: revertir el commit; no hay
migración de datos ni cambios de API.
