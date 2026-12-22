# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el código:

- `frontend/src/app/` agrupa por tipo: `component/` (32 archivos), `service/` (11
  servicios + 2 interceptors), `models/` (6 archivos), `store/` (2 stores) y
  `gym-selected.guard.ts` en la raíz. Las rutas lazy cargan componentes sueltos
  (`app.routes.ts` apunta a `component/gyms/gyms.component`, etc.).
- `GymComponent` (`component/gym/`) es el formulario de creación de raid (ruta
  `formato`): importa `LevelService`, `RaidsService`, `FormatService`,
  `GymSelectionService` y `PokemonSearchComponent`. `GymsComponent` y
  `GymComponent` comparten estado por `GymSelectionService`.
- `RaidRealtimeService` (SSE) lo inyectan `HeaderComponent` y `RaidsComponent`;
  `AppComponent` lo instancia al arrancar para notificar desde cualquier pantalla.
- `models/pokemon-type-colors.ts` es presentación pura (colores, labels, URL de
  íconos SVG, helpers de contraste), consumido por `shared/type-pill`,
  `raid-card` y el formulario. `service/format.service.ts` mezcla helpers de
  formato del texto de raid (`formatTime12h`, `weatherBoostIcons`, `buildMapUrl`)
  con `buildOsmEmbedUrl`, usado por `raid-map-modal`.
- `angular.json` sirve los assets desde `src/app/assets` (output `assets`);
  `typeIconUrl()` devuelve `assets/type-icons/<tipo>.svg`.
- Aliases en `tsconfig.json`: `@app/*` → `./src/app/*`, `@comp/*` →
  `./src/app/component/*`, `@env/*` → `./src/environments/*`.
- El backend ya está organizado por feature (`raid`, `pokemon`, `gym`, `level`).

## Goals / Non-Goals

**Goals:**

- Una feature por workflow de pantalla, con componentes, servicios HTTP, stores,
  guardas y modelos dentro de su carpeta, y su propio `*.routes.ts` lazy.
- `core/` y `shared/` sin dependencias hacia features; dependencias entre features
  explícitas y mínimas.
- Un feature por ruta lazy; `app.routes.ts` como composición.
- Mantener intactas convenciones vigentes: zoneless, `OnPush`, signals,
  `httpResource`, stores `@ngrx/signals`, tests colocalizados, aliases de ruta,
  `pnpm format` / `pnpm lint` en verde.

**Non-Goals:**

- No se cambia comportamiento, rutas URL, payloads, endpoints ni lógica de
  servicios/stores/componentes; es un movimiento de archivos e importaciones.
- No se introducen librerías Nx ni capas internas por feature
  (`ui/`/`data-access/`/`domain/`).
- No se toca el backend ni los specs de comportamiento (`frontend`,
  `project-structure`).

## Decisions

### 1. Feature = workflow de pantalla, no entidad de backend

Las features son `gyms` (listado), `raid-form` (formulario), `raids` (listado),
`pokemons` (buscador) y `levels` (solo data-access). No es 1:1 con las entidades
del backend: `raid-form` y `raids` comparten la entidad `Raid` pero son pantallas
distintas; `pokemons` no tiene ruta propia, es un buscador reutilizable.

*Alternativa descartada:* espejar las entidades del backend (`gym/`, `pokemon/`,
`level/`, `raid/`). Dejaría el formulario de raid partido entre `gym/` y
`raid/` y no reflejaría el flujo real.

### 2. Estructura destino

```
frontend/src/app/
├── core/
│   ├── http/               auth.interceptor, credentials.interceptor, auth-navigation.service
│   ├── realtime/           raid-realtime.service
│   └── theme/              theme.service
├── shell/
│   ├── header/             header.component.*
│   └── app.component.*
├── features/
│   ├── gyms/               gyms.routes.ts, gyms.component.*, gym-card/,
│   │                       gyms.service.ts, gyms-list.store.ts,
│   │                       gym-selection.service.ts, models/gym.ts
│   ├── raid-form/          raid-form.routes.ts, raid-form.component.* (antes gym/),
│   │                       gym-selected.guard.ts, format.service.ts,
│   │                       models/raid-form.ts, models/raid.ts (RaidCreateRequest)
│   ├── raids/              raids.routes.ts, raids.component.*, raid-card/,
│   │                       raid-map-modal.component.ts, raids.service.ts,
│   │                       raid-list.store.ts, models/raid.ts (Raid, RaidPage,
│   │                       RaidRealtimeEvent)
│   ├── pokemons/           pokemon-search.component.*, pokemons.service.ts,
│   │                       models/pokemon.ts
│   └── levels/             level.service.ts, models/level.ts
├── shared/
│   ├── ui/                 list-state, pager, type-pill
│   └── utils/              pokemon-type-colors.ts, osm.ts (buildOsmEmbedUrl)
├── app.routes.ts           shell + lazy de features/*.routes.ts
└── app.config.ts           interceptors desde core/http
```

Cada feature expone su ruta en `*.routes.ts` (lazy `loadChildren` o
`loadComponent` según convenga; se mantiene el patrón actual de
`loadComponent` si no hay más de un componente por ruta).

### 3. Reglas de dependencia

```
core ──► (nada)
shared ─► (nada)
shell ─► core, shared
features ─► core, shared, otra feature SOLO si hay dependencia real:
            raid-form ─► gyms (GymSelectionService), pokemons, levels
            raids ─► core/realtime
```

`GymSelectionService` queda en `features/gyms/`: su dueño natural es el listado
quien crea la selección; `raid-form` es consumidor. Si en el futuro otro
workflow lo necesitara, se promueve a `core/`.

### 4. `raid-realtime` va a `core/realtime/`

Excepción aceptada: `core/realtime/raid-realtime.service` importa `Raid` y
`RaidRealtimeEvent` con `import type` desde `features/raids/models/raid` (el
tipo `Raid` referencia modelos de `gyms`, `levels`, `pokemons` y `raid-form`,
de modo que promoverlo a `shared/` invertiría más dependencias). Como
`import type` se borra en compilación, no hay dependencia de runtime: la
regla de la Decisión 3 aplica a importaciones de runtime.

El canal SSE se instancia en `AppComponent` y lo consumen `HeaderComponent` y
`RaidsComponent`: es infraestructura transversal, no un detalle del listado.
Moverlo a `features/raids/` obligaría a `shell/header` a depender de una
feature, invirtiendo la flecha.

### 5. `pokemon-type-colors` y `buildOsmEmbedUrl` van a `shared/utils/`

Ambos son presentación pura sin estado ni HTTP. `shared/type-pill` ya depende
de `pokemon-type-colors`; dejarlo en `models/` (junto a DTOs de API) o en
`features/pokemons/` haría que `shared` dependa de una feature. El resto de
`format.service.ts` (formato del texto de la raid) queda en `features/raid-form/`.

### 6. Assets a `src/assets/`

`src/app/assets/` no es la raíz de assets que Angular espera; `angular.json`
apunta a `src/app/assets` con output `assets`. La migración mueve los SVG a
`src/assets/type-icons/` y actualiza el `input` de `angular.json` en `build` y
`test`. `typeIconUrl()` no cambia (sigue devolviendo `assets/type-icons/...`).

### 7. Aliases

`tsconfig.json` pasa de `@comp/*` → `component/` a:

```
@app/*      → ./src/app/*
@core/*     → ./src/app/core/*
@features/* → ./src/app/features/*
@shared/*   → ./src/app/shared/*
@env/*      → ./src/environments/*
```

Sin barrels: cada importación apunta al archivo concreto (convención de
best practices Angular: evitar re-exportaciones en `index.ts`).

### 8. Migración incremental, un paso verificable por vez

El orden de aplicación (ver `tasks.md`) mueve primero `core/` y `shared/` (hojas
sin dependencias de features), luego cada feature de forma independiente y por
último `app.routes.ts`/`app.config.ts`/aliases. Cada paso termina con
`pnpm test`, `pnpm lint`, `pnpm format:check` y `pnpm build` en verde; si un
paso falla, se revierte ese paso sin tocar los anteriores.

## Risks / Trade-offs

- [Importaciones rotas tras cada movimiento] → Mitigación: mover con el editor /
  herramienta de refactors y verificar con `pnpm build` + `tsc` tras cada paso;
  los tests colocalizados detectan la mayoría de los errores.
- [`@comp/*` se retira y hay imports en specs/componentes] → Mitigación: búsqueda
  global de `@comp/` antes de cambiar `tsconfig.json` y reemplazar por
  `@features/*` / `@shared/*` según el destino.
- [`typeIconUrl()` deja de resolver si `angular.json` no se actualiza] →
  Mitigación: verificar que `pnpm build` copia `src/assets/type-icons/*.svg` a
  `dist/.../assets/` y que la URL servida coincide.
- [Fricción si una feature futura necesita algo de otra] → Mitigación: la regla
  de dependencia de la Decisión 3 deja la promoción a `core/`/`shared/` como
  salida prevista; no se bloquea el refactor.
- [Costo de migración sobre una app pequeña] → Trade-off aceptado: el formulario
  de raid ya toca 4 servicios; la estructura por features paga ese costo al
  primer cambio que toque más de una pantalla.

## Migration Plan

1. Crear `core/` y `shared/` (decisiones 4 y 5) sin tocar features; verificar.
2. Mover `features/gyms/`, luego `features/raids/`, luego `features/pokemons/` y
   `features/levels/`; verificar tras cada una.
3. Mover `features/raid-form/` (antes `component/gym/`) y su guard; verificar.
4. Mover `shell/` (header + app.component) y cablear `app.routes.ts` con los
   `*.routes.ts` de cada feature; verificar.
5. Mover assets a `src/assets/` y actualizar `angular.json`; verificar build.
6. Actualizar aliases en `tsconfig.json` y reescribir importaciones; verificar
   `pnpm format`, `pnpm lint`, `pnpm test`, `pnpm build`.

Rollback: la migración es solo de archivos; revertir el commit del paso en
curso restaura el estado anterior sin pérdida de datos ni de comportamiento.
