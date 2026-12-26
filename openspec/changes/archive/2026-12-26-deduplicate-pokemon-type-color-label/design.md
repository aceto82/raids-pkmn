# Design

## Context

`shared/utils/pokemon-type-colors.ts` ya es la fuente única de los mapas
`POKEMON_TYPE_COLORS` y `POKEMON_TYPE_LABELS` (`Record<PokemonTypeName, ...>`)
y de helpers con entrada `string` (`typeIconUrl`, `typeTextColor`). Los
modelos llegan del backend como `string[]` (`Raid.bossTypes`,
`Pokemon.types`), por lo que los tres consumidores (`raid-card`,
`raid-form`, `type-pill`) repiten el cast a `Record<string, string>` y el
fallback para tipos desconocidos. La duplicación y el alcance están
descritos en `proposal.md`.

## Goals / Non-Goals

**Goals:**

- Una única definición de la resolución de color y de etiqueta de tipo,
  con un solo sitio que convierta el mapa tipado a búsqueda por `string`.
- Preservar el comportamiento observable: fallback de color en el color de
  `normal` y fallback de etiqueta en el propio nombre del tipo.
- Cobertura unitaria directa de los helpers, incluidos tipos desconocidos.

**Non-Goals:**

- Cambios de comportamiento, de textos, de normalización de mayúsculas o
  de los mapas de colores/etiquetas.
- Tocar `format.service`: su cast es sobre `WEATHER_BOOST_ICONS`, con
  semántica distinta (ignorar desconocidos), no un fallback.
- Otras duplicaciones del informe de revisión (Leaflet, templates inline,
  Raids ↔ Gyms), fuera de este cambio.

## Decisions

### D1. Helpers `pokemonTypeColor` / `pokemonTypeLabel` con entrada `string`

```ts
export function pokemonTypeColor(type: string): string {
  return (POKEMON_TYPE_COLORS as Readonly<Record<string, string>>)[type]
    ?? POKEMON_TYPE_COLORS.normal;
}

export function pokemonTypeLabel(type: string): string {
  return (POKEMON_TYPE_LABELS as Readonly<Record<string, string>>)[type] ?? type;
}
```

- **Fallback de color desde el mapa, no literal:** usar
  `POKEMON_TYPE_COLORS.normal` elimina la tercera copia del literal
  `'#919AA2'` y garantiza que el fallback sigue siendo el color de
  `normal` si ese valor cambia.
- **Alternativa descartada:** entrada `PokemonTypeName`. Los consumidores
  reciben `string` del backend; obligar a un cast en cada llamada solo
  movería la fricción, no la eliminaría.
- **Alternativa descartada:** nombres `typeColor` / `typeLabel` para
  alinearse con `typeIconUrl` / `typeTextColor`. Se siguen los nombres
  propuestos en la revisión (`pokemonTypeColor` / `pokemonTypeLabel`),
  que dejan explícito el dominio; el costo es una ligera inconsistencia
  de prefijo, aceptada.

### D2. Los consumidores eliminan su lógica local, sin tocar plantillas

`raid-card` y `raid-form` borran `colorOf()` y llaman
`pokemonTypeColor(...)` en sus computeds (`bossTint`/`panelColor` y
`firstTypeColor`/`panelColor`); `type-pill` reemplaza sus dos computeds
por los helpers. Ninguna plantilla ni estilo cambia, y los specs
existentes deben pasar sin cambios de expectativas.

### D3. Tests en el util, no en los componentes

`pokemon-type-colors.spec.ts` cubre: tipo conocido (color y etiqueta),
tipo desconocido (color → `normal`, etiqueta → el propio input) y que
los helpers consultan los mapas existentes (p. ej. `grass`/`poison`).
Los specs de `type-pill` ya ejercen el fallback desconocido a nivel de
componente y no necesitan cambios.

## Risks / Trade-offs

- [Un futuro cambio en un helper altera las tres pantallas] → Aceptado:
  es el objetivo (una sola fuente de verdad); los specs del util y de
  `type-pill` detectan regresiones.
- [Un tipo desconocido con capitalización distinta (p. ej. `Fire`) cae
  en el fallback] → Comportamiento actual preservado a propósito; el
  backend devuelve los tipos en minúsculas y no se introduce
  normalización en este cambio.

## Migration Plan

Refactorización en un solo cambio, sin despliegue intermedio: agregar
los helpers y sus tests, migrar los tres consumidores, ejecutar
`pnpm format`, `pnpm lint` y `pnpm test`. Rollback: revertir el commit;
no hay migración de datos ni cambios de API.
