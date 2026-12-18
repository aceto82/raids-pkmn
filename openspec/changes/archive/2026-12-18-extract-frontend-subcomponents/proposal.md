# Proposal

## Why

Los tres componentes de listado/formulario del frontend (`raids.component.ts` 766 líneas, `gym.component.ts` 712, `gyms.component.ts` 556) son monolitos con template y styles inline, y han crecido desde la revisión del 2026-12-16 en la dirección equivocada. Verificando contra el código actual existen duplicaciones literales: el paginador (markup ~35 líneas + computeds `pageWindow`/`hasLeadingGap`/`hasTrailingGap` + ~50 líneas de estilos) está copiado entre `gyms` y `raids`; la pastilla de tipo (`type-pill`, markup idéntico + estilos con variantes) entre `gym` y `raids`; y la tarjeta de raid (~90 líneas de template) vive embebida en el `@for` de `raids`. Extraer subcomponentes ahora, antes de que sigan creciendo, reduce el costo de todo cambio futuro y estandariza la presentación.

## What Changes

- Extraer `PagerComponent` (presentacional, signals): inputs `page`/`totalPages`, output `pageChange`; la ventana de números, los gaps y los chevrons viven dentro del componente. Reemplaza la copia duplicada en `GymsComponent` y `RaidsComponent` (markup, computeds y estilos).
- Extraer `TypePillComponent`: input tipado `PokemonTypeName`, colores/etiqueta/icono desde `pokemon-type-colors.ts` (que queda como fuente de datos, sin cambios). Reemplaza el markup duplicado en `GymComponent` y `RaidsComponent` y estandariza las variantes de estilo actuales (gap/font-size distintos entre ambos).
- Extraer `RaidCardComponent`: presentación de una raid (badges Shiny/Oscuro/clima, type-pills, chips de nivel/ronda, panel de sprite, datos del gym, footer con hora/confirmados/acciones). Inputs `raid` y outputs `openMap`/`delete`/`toggleConfirm`. `RaidsComponent` queda solo con estado, SSE y polling.
- Separar templates y styles de los tres monolitos a archivos `.html`/`.scss` (ningún componente del proyecto los tiene hoy).
- Ajustar los specs existentes (`gym`, `raids`, `gyms`) moviendo los tests de paginación y presentación al nuevo `pager.spec` / componentes extraídos, sin cambiar el comportamiento cubierto.
- Fase 2 opcional en el plan original (marcada como tal en tasks): `GymCardComponent` y `ListStateComponent` (loading/error/empty); implementada dentro de este change por decisión explícita del usuario (tasks 6.1/6.2 completadas).

No es un cambio de comportamiento: la UX, los contratos con el backend y el flujo de usuario quedan idénticos.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. Es un refactor puro de estructura de componentes: el spec `frontend` describe comportamiento de usuario (listado, paginación, formulario, tema) y ninguno de sus requirements cambia. Por eso el change se marca con `skip_specs: true`.

## Impact

- **Código**: `frontend/src/app/component/` — nuevos componentes standalone bajo `shared/` (o equivalentes) y reescritura de los templates de `gyms`, `raids` y `gym` como referencia a subcomponentes. Sin cambios en servicios, stores, modelos ni backend.
- **Tests**: ajustes en `gyms.component.spec.ts`, `raids.component.spec.ts`, `gym.component.spec.ts`; nuevos specs para `PagerComponent` y `TypePillComponent` (y `RaidCardComponent`).
- **Estilos**: las reglas `.pager*`, `.type-pill*` dejan de estar duplicadas en los `styles:` inline; los tokens `--rp-*` existentes no cambian.
- **Dependencias**: ninguna nueva.