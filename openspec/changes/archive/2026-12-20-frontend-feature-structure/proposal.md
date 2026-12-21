# Proposal

## Why

El frontend está organizado por tipo técnico (`component/`, `service/`, `models/`, `store/`)
en lugar de por funcionalidad: una pantalla como el formulario de raid toca 4+ servicios,
stores y modelos dispersos, `shared/` depende de `models/pokemon-type-colors` y
`gym-selected.guard.ts` vive huérfano en la raíz. Mover a una estructura por features
(core / shell / features / shared) hace visible cada workflow, acota el lazy-loading por
ruta y evita que una pantalla modifique archivos de carpetas ajenas.

## What Changes

- Reorganizar `frontend/src/app/` de estructura por tipo a estructura por features,
  sin cambiar comportamiento visible, rutas, endpoints ni APIs:
  - `core/`: infraestructura transversal (interceptors HTTP, navegación de auth, tema,
    canal SSE de raids en tiempo real).
  - `shell/`: `HeaderComponent` y el contenedor de la aplicación.
  - `features/`: un directorio por workflow de pantalla — `gyms` (listado, ruta `""`),
    `raid-form` (formulario, ruta `formato`), `raids` (listado, ruta `raids`),
    `pokemons` (buscador reutilizable) y `levels` (solo data-access, sin UI).
  - `shared/`: componentes UI tontos (`list-state`, `pager`, `type-pill`) y utilidades
    puras de presentación (`pokemon-type-colors`, constructor de URL de embed de OSM).
- Cada feature pasa a tener su propio `*.routes.ts` con lazy-loading; `app.routes.ts`
  queda como composición de shell + rutas de features.
- Renombrar el workflow `component/gym/` a `features/raid-form/` (su contenido es el
  formulario de creación de raid, no un gym) y mover `gym-selected.guard.ts` junto a él.
- Partir `service/format.service.ts`: el formato de texto de la raid queda en
  `features/raid-form/`; `buildOsmEmbedUrl` se mueve a `shared/utils/`.
- Mover `src/app/assets/type-icons/` a `src/assets/type-icons/`.
- Actualizar los aliases de `tsconfig.json` (`@comp/*` deja de apuntar a `component/`;
  se introducen `@core/*`, `@features/*` y `@shared/*`).
- No se introducen capas internas por feature (`ui/`/`data-access/`/`domain/`): cada
  feature agrupa componentes, servicios, stores y modelos de forma plana.
- Sin barrels (`index.ts`): las importaciones apuntan al archivo concreto.

## Capabilities

### New Capabilities

<!-- Sin nuevas capacidades: es un refactor de organización interna. -->

### Modified Capabilities

<!-- Sin cambios de comportamiento: ninguna requirement de `frontend` ni de
     `project-structure` cambia. El cambio es puramente estructural. -->

## Impact

- Afección: solo `frontend/` (mover carpetas/archivos, reescribir importaciones y
  aliases en `tsconfig.json`). No se tocan endpoints REST, payloads, rutas URL,
  navegación, servicios HTTP ni stores en su lógica.
- El `.openspec.yaml` del cambio declara `skip_specs: true`: no hay delta de specs
  porque las specs describen comportamiento y este cambio no lo altera.
- Verificación: tras cada paso de migración, `pnpm test`, `pnpm lint`,
  `pnpm format:check` y `pnpm build` en verde (convenciones de `AGENTS.md`).
