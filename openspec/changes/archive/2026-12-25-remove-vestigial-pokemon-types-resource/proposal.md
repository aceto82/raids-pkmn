# Proposal

## Why

Tras el change `refresh-pokemon-types-from-pokeapi`, el recurso empaquetado `pokemon-types.json` quedó vestigial: `loadTypesById()` sigue cargándolo en el arranque, pero su resultado ya no se lee en ningún sitio — los tipos del arranque salen de los `types` embebidos en `pokemons.json` y el refresco reconstruye el mapa desde los endpoints `/type/*`. Mantenerlo induce a error (editar el recurso no cambia nada), conserva una clave de configuración y dos escenarios de spec que describen comportamiento no observable.

## What Changes

- **Eliminación del recurso vestigial**: se borra `backend/src/main/resources/pokemon-types.json` y su test fixture `backend/src/test/resources/test-pokemon-types.json`.
- **Eliminación de la carga estática de tipos**: se retira `loadTypesById()` y el campo `typesById` (sin lectores desde el refresco por `/type`) de `PokemonDataLoader`; `load()` ya no carga ningún mapa de tipos.
- **Eliminación de la configuración**: se retira `typesResource` de `PokemonProperties.Data` y la clave `pokemon.data.types-resource` de `application.yml`.
- **Limpieza de tests**: se simplifica el helper `newLoader` de `PokemonDataLoaderTest` (sin sobrecarga por recurso de tipos) y se elimina el test `loadToleratesNonNumericTypeKeysAndKeepsValidOnes`, cuya tolerancia ya no existe.
- **Delta de spec**: el requisito de tipos se reemite como "Tipos de Pokémon desde la PokeAPI y snapshot empaquetado", declarando que los tipos del arranque sin red provienen del snapshot empaquetado de Pokémon, y se retiran los dos escenarios que dependían del recurso de tipos empaquetado.
- Sin cambios en la API REST, el frontend ni el comportamiento observable: el arranque sin red y el refresco quedan exactamente como tras el change anterior.

## Capabilities

### New Capabilities

- (ninguna)

### Modified Capabilities

- `pokemon-service`: el requisito de tipos se reemite como "Tipos de Pokémon desde la PokeAPI y snapshot empaquetado" para declarar la fuente real de los tipos del arranque (snapshot empaquetado de Pokémon) y se retiran los escenarios del recurso de tipos empaquetado, que deja de existir.

## Impact

- **Backend**: `PokemonDataLoader.java`, `PokemonProperties.java`, `application.yml`, y los tests `PokemonDataLoaderTest` y `PokemonCatalogRefreshJobTest` (construcción de `PokemonProperties.Data`).
- **Recursos**: se eliminan `pokemon-types.json` (producción) y `test-pokemon-types.json` (tests).
- **Spec**: delta sobre `openspec/specs/pokemon-service/spec.md`.
- **Sin impacto**: endpoints REST, frontend, refresco periódico, snapshot `pokemons.json`.
