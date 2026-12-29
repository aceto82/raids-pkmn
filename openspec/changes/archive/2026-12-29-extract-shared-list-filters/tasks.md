# Tasks

## 1. Componente compartido de filtros

- [x] 1.1 Crear `ListFiltersComponent` en
      `frontend/src/app/shared/ui/list-filters/` (template, estilos y spec):
      presentacional, `OnPush`, inputs de las señales de filtro (`cities`,
      `city`, `nearbyActive`, `nearbyBlocked`, `radiusKm`, `radiusOptions`,
      `idPrefix`, `nearbyAriaLabel`) y outputs `cityChange`, `nearbyToggle` y
      `radiusChange`; ids construidos con `idPrefix` y host `display: contents`
      para participar del flex del padre. Su spec cubre la emisión de los tres
      outputs y la preservación de ids.
- [x] 1.2 Migrar `RaidsComponent` a `<app-list-filters>` (reemplazo de la
      toolbar completa) y `GymsComponent` a `<app-list-filters>` conservando
      el buscador antes del hijo y el toggle de mapa después; los handlers
      `onCityChange`, `onNearbyToggle` y `onRadiusChange` se quedan en los
      padres y los estilos de campo pasan al hijo.
- [x] 1.3 Verificar que los specs de `raids.component`, `gyms.component` y
      `list-filters` pasan, que `pnpm build` compila y que `pnpm format` y
      `pnpm lint` quedan en verde.
