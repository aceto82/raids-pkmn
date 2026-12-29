# Proposal

## Why

La barra de filtros de ciudad + "Cerca de mí" + radio está duplicada casi
literalmente en `raids.component.html` y `gyms.component.html` (mismos
controles Material, mismas clases CSS y mismos handlers
`onCityChange`/`onNearbyToggle`/`onRadiusChange`). Es la única duplicación
real entre ambos listados: el listado como tal ya está extraído (cards,
stores, `PagerComponent`, `ListStateComponent`). `PagerComponent` ya se
extrajo por exactamente esta duplicación; la toolbar sigue pendiente.

## What Changes

- Nuevo componente presentacional `ListFiltersComponent` en
  `frontend/src/app/shared/ui/list-filters/`: recibe las señales de filtro
  como inputs (`cities`, `city`, `nearbyActive`, `nearbyBlocked`,
  `radiusKm`, `radiusOptions`, `idPrefix`, `nearbyAriaLabel`) y emite
  `cityChange`, `nearbyToggle` y `radiusChange`. Los handlers, señales y
  resets de paginación se quedan en cada padre.
- `RaidsComponent` reemplaza su toolbar por `<app-list-filters>`; `GymsComponent`
  conserva el buscador (antes del hijo) y el toggle de mapa (después), y el
  hijo cubre solo ciudad + cercanía + radio.
- Los ids (`#raid-city`, `#raid-nearby`, `#gym-city`…) se preservan mediante
  `idPrefix`, porque los specs de ambos listados los consultan; los estilos
  de campo pasan al hijo y cada padre conserva su wrapper.
- Sin cambios de comportamiento: mismas peticiones, mismos resets de
  paginación y misma exclusividad ciudad/cercanía.

## Capabilities

### New Capabilities

<!-- Ninguna: refactor puro sin cambio de comportamiento. -->

### Modified Capabilities

<!-- Ninguna: no cambia ningún requirement de spec. El change declara
     `skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- Archivos afectados: nuevo `frontend/src/app/shared/ui/list-filters/`
  (componente + spec) y `raids.component.*` / `gyms.component.*`
  (template, clase e estilos de toolbar).
- Verificación: specs de `raids.component`, `gyms.component` y el nuevo
  componente, `pnpm build`, `pnpm format` y `pnpm lint` en verde.
