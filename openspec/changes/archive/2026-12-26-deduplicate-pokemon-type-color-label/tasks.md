# Tasks

## 1. Helpers compartidos de color y etiqueta

- [x] 1.1 Agregar `pokemonTypeColor(type: string)` y `pokemonTypeLabel(type: string)` en `shared/utils/pokemon-type-colors.ts` (fallback de color: `POKEMON_TYPE_COLORS.normal`; fallback de etiqueta: el propio `type`) y verificar que `pokemon-type-colors.spec.ts` cubre tipo conocido y desconocido para ambos helpers
- [x] 1.2 Verificar que no queda ningún cast `as Record<string, string>` sobre `POKEMON_TYPE_COLORS`/`POKEMON_TYPE_LABELS` fuera de `pokemon-type-colors.ts`

## 2. Migración de consumidores

- [x] 2.1 Eliminar `colorOf()` de `raid-card.component.ts` y usar `pokemonTypeColor` en `bossTint` y `panelColor`; verificar que `raid-card` spec pasa sin cambios de expectativas
- [x] 2.2 Eliminar `colorOf()` de `raid-form.component.ts` y usar `pokemonTypeColor` en `firstTypeColor` y `panelColor`; verificar que `raid-form` spec pasa sin cambios de expectativas
- [x] 2.3 Reemplazar en `type-pill.component.ts` los casts locales por `pokemonTypeColor` y `pokemonTypeLabel`; verificar que `type-pill.component.spec.ts` pasa sin cambios de expectativas

## 3. Verificación de integración

- [x] 3.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan verdes
- [x] 3.2 Ejecutar `pnpm test` en `frontend/` y verificar 0 fallos, sin reducir el número de tests respecto a la base

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
