# Proposal

## Why

La resolución de color y etiqueta de un tipo de Pokémon está duplicada: `colorOf()`
es idéntico en `raid-card` y `raid-form`, y el cast
`POKEMON_TYPE_COLORS as Record<string, string>` (y el equivalente sobre
`POKEMON_TYPE_LABELS`) se repite en `raid-card`, `raid-form` y `type-pill`.
Es una de las duplicaciones detectadas en la revisión frontend de
2026-12-26: cualquier cambio en el fallback para tipos desconocidos debe
hacerse en varios sitios y puede divergir silenciosamente.

## What Changes

- Exportar `pokemonTypeColor(type: string): string` y
  `pokemonTypeLabel(type: string): string` desde
  `shared/utils/pokemon-type-colors.ts`, centralizando ahí la única
  conversión de los mapas tipados `Record<PokemonTypeName, ...>` a
  búsqueda por `string`.
- Eliminar el método privado `colorOf()` de `raid-card` y de `raid-form`
  y consumir el helper compartido.
- Consumir ambos helpers desde `type-pill`, eliminando sus casts locales.
- Preservar exactamente el comportamiento actual: el color de un tipo
  desconocido cae en el color de `normal` (`#919AA2`) y la etiqueta de un
  tipo desconocido muestra el propio nombre del tipo. Sin normalización
  de mayúsculas ni cambios de textos.
- Sin cambios de comportamiento observable, de API ni de backend.
  `format.service` queda fuera de alcance: su cast es sobre
  `WEATHER_BOOST_ICONS`, un mapa distinto con otra semántica (ignorar
  tipos desconocidos, no fallback).

## Capabilities

### New Capabilities

<!-- Ninguna: refactorización interna sin comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: la resolución de color/etiqueta de tipo ya está especificada
     en `frontend` y no cambia. -->

## Impact

- `frontend/src/app/shared/utils/pokemon-type-colors.ts` (+ su spec):
  nuevos helpers `pokemonTypeColor` y `pokemonTypeLabel`.
- `frontend/src/app/features/raids/raid-card/raid-card.component.ts`:
  eliminar `colorOf()`, usar el helper.
- `frontend/src/app/features/raid-form/raid-form.component.ts`: eliminar
  `colorOf()`, usar el helper.
- `frontend/src/app/shared/ui/type-pill/type-pill.component.ts`: usar
  ambos helpers; sin cambios de plantilla ni de estilos.
- Tests: extender `pokemon-type-colors.spec.ts` con casos conocidos y
  desconocidos de ambos helpers; los specs existentes de `raid-card`,
  `raid-form` y `type-pill` deben seguir verdes sin cambios de
  expectativas.
- Gates: `pnpm format`, `pnpm lint` y `pnpm test` en `frontend/`.
