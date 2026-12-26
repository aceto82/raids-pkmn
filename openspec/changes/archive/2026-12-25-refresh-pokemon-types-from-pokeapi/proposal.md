# Proposal

## Why

El refresco del catálogo (inicial y periódico cada 6 h) solo reemplaza la lista de Pokémon desde `/pokemon`; el mapa `id→tipos` sigue siendo el snapshot estático `pokemon-types.json` cargado una vez al arranque. Por tanto, cualquier Pokémon nuevo que la PokeAPI incorpore (nueva generación o formas) entra al catálogo sin tipos (`getOrDefault(id, List.of())` en `PokemonDataLoader`), degradando lista, detalle y tarjetas de raid sin que nada falle visiblemente. Hoy snapshot y API coinciden (1351 registros), así que el hueco es latente, pero el refresco periódico lo haría más visible en cuanto la API crezca: el catálogo se actualiza y los tipos quedan congelados.

## What Changes

- El refresco desde la PokeAPI pasa a reconstruir el mapa `id→tipos` en cada ciclo por **inversión de los endpoints `/type/*`**: se consulta el listado de tipos y cada tipo, y se invierte la pertenencia `pokemon[]` (con su `slot`) a un mapa `id→tipos` ordenado por `slot`.
- `pokemons` y `typesById` se reemplazan **como una sola unidad y solo si el ciclo completo responde** (listado y tipos): ante cualquier fallo, el retry/backoff existente reintenta el ciclo entero y se conserva el catálogo y los tipos anteriores.
- El snapshot estático `pokemon-types.json` se mantiene como fallback exclusivo del arranque sin red; deja de ser la fuente de verdad tras un refresco exitoso.
- Un id presente en `/pokemon` pero ausente del union de `/type/*` degrada a lista de tipos vacía, sin fallar el refresco.
- Sin cambios en la API REST, en el frontend ni en la programación del refresco periódico.

## Capabilities

### New Capabilities

- (ninguna)

### Modified Capabilities

- `pokemon-service`: el requisito "Tipos de Pokémon desde mapeo estático" se reemplaza por tipos refrescados desde la PokeAPI por inversión de `/type`, y el escenario de refresco periódico/inicial pasa a incluir el reemplazo conjunto de catálogo y tipos.

## Impact

- **Backend**: `backend/src/main/java/com/raids/pkmn/pokemon/adapter/out/catalog/PokemonDataLoader.java` (nueva obtención de tipos, construcción local y reemplazo conjunto) y sus tests `PokemonDataLoaderTest` (mocks de `/type/*`). Sin nuevas propiedades de configuración: reutiliza `pokemon.api.base-url` y el `RestClient` existente.
- **Spec**: delta sobre `openspec/specs/pokemon-service/spec.md`.
- **Sin impacto**: endpoints REST, frontend, `PokemonCatalogRefreshJob`, snapshots empaquetados (siguen siendo el fallback de arranque).
