# Proposal

## Why

La card del jefe de incursión muestra hoy un sprite genérico, el nombre y dos checkboxes, sin información útil de golpe (número de Pokédex, tipos) y sin seguir el lenguaje visual que el proyecto quiere adoptar, basado en el diseño de Pokédex de la comunidad en Figma. Rediseñarla hace la raid más informativa y atractiva para quien la comparte.

## What Changes

- Rediseñar la card del jefe del formulario de raid según el diseño de Figma (nodo `679-12481`): número de Pokédex (`N°001`), nombre en negrita, pills de tipos con sus iconos, y panel lateral coloreado con marca de agua del tipo y el sprite centrado. Se **omite el icono de corazón** del diseño.
- Cambiar la URL base de los sprites a las ilustraciones oficiales: `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/{id}.png`, y la variante shiny bajo `.../other/official-artwork/shiny/{id}.png`.
- Añadir el campo `types` (lista de tipos) a las respuestas de Pokémon del backend, alimentado por un **mapeo estático `id→tipos`** empaquetado como recurso de la aplicación e incluido también en el snapshot de fallback.
- Integrar en el frontend los 18 iconos de tipos (provenientes de `tipos.svg`, lámina plana de Figma) como SVGs individuales, más un mapa `tipo→color` que da fondo a las pills, al panel lateral y al tinte de fondo de la card.
- Los toggles Shiny/Oscuro y el texto generado (`FormatService`) no cambian.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `pokemon-service`: las respuestas de lista y detalle incluyen los tipos del Pokémon y las URLs de sprite se derivan de la base de official-artwork (normal y shiny).
- `frontend`: la card del jefe de incursión muestra número de Pokédex, nombre, tipos con icono y sprite official-artwork según el diseño de Figma, sin icono de corazón.

## Impact

- **Backend**: `PokemonDataLoader` (base de sprites + carga del mapa de tipos), `PokemonInfoRecord`, `PokemonSprites`, respuestas `PokemonSummary`/`PokemonResponse`/`PokemonPageResponse`, snapshot `pokemons.json` (regenerar con tipos y nuevas URLs), nuevo recurso empaquetado `pokemon-types.json`.
- **Frontend**: `models/pokemon.ts` (campo `types`), `gym.component.ts` (template y estilos de la card `.boss`), nuevos assets `frontend/src/app/assets/type-icons/*.svg` (18 iconos) y mapa `tipo→color`.
- **API**: aditivo (campo nuevo `types`); las URLs de sprite cambian de valor pero no de contrato, por lo que no hay cambio breaking para el frontend.
- **Texto generado**: sin cambios.