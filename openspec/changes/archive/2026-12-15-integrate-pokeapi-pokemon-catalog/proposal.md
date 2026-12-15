# Proposal

## Why

El catálogo de Pokémon del backend es un JSON estático de 26 entradas mantenido a mano, y sus URLs de sprites apuntan a rutas inexistentes del repo de PokeAPI (404), por lo que los sprites no cargan en el frontend. Integrar PokeAPI como origen de datos da el Pokédex completo con sprites válidos y sin mantenimiento manual.

## What Changes

- Reemplazar la fuente estática `pokemons.json` por la carga del catálogo desde PokeAPI (`GET https://pokeapi.co/api/v2/pokemon`, paginado) al arrancar la aplicación.
- Catálogo **completo**: todos los Pokémon que devuelve la API (actualmente ~1351), con su id numérico y nombre.
- Sprites derivados determinísticamente del id (`sprites/pokemon/{id}.png` y `sprites/pokemon/shiny/{id}.png`), corrigiendo las URLs 404 actuales.
- **Fallback**: si PokeAPI no responde al arrancar, se carga un snapshot JSON empaquetado (regenerado desde la API con las URLs correctas) para que la aplicación siga arrancando.
- Los endpoints (`GET /api/v1/pokemons`, `GET /api/v1/pokemons/{id}`), el repositorio en memoria, el servicio y el frontend **no cambian**.

## Capabilities

### New Capabilities

(Ninguna)

### Modified Capabilities

- `pokemon-service`: el catálogo pasa a cargarse desde PokeAPI al arrancar (catálogo completo, sprites válidos derivados del id), con fallback a un snapshot empaquetado cuando la API externa no está disponible.

## Impact

- **Backend**: `PokemonDataLoader` (se reescribe para consultar PokeAPI con `RestClient` y paginar), nueva configuración `pokemon.api.base-url` (por defecto `https://pokeapi.co/api/v2`), tests del loader actualizados.
- **Recursos**: `backend/src/main/resources/pokemons.json` se regenera como snapshot de fallback con las URLs de sprites correctas.
- **Sin cambios** en frontend, base de datos, docker-compose ni dependencias nuevas (RestClient viene con spring-web).
- **Riesgo asumido**: el arranque depende de PokeAPI o del snapshot de fallback; no hay caché externa (decisión: sin Redis).