# Proposal

## Why

`PokemonDataLoader` refresca el catálogo de Pokémon una sola vez, de forma asíncrona, tras el arranque; si la PokeAPI falla, no reintenta y el catálogo queda obsoleto hasta reiniciar la aplicación (hallazgo P2 #10 del informe de revisión backend de 2026-12-23). Un fallo transitorio de la PokeAPI o un nuevo Pokédex publicado en caliente dejan a los consumidores sirviendo datos viejos sin ningún mecanismo de recuperación.

## What Changes

- Refresco periódico del catálogo desde la PokeAPI mediante un job programado (`@Scheduled`) con intervalo configurable (por defecto 6 h), además del refresco inicial tras el arranque, que se mantiene.
- Reintentos con backoff exponencial dentro de cada ciclo de refresco (por defecto 3 intentos, backoff inicial de 5 s duplicándose), conservando el último catálogo bueno cuando se agotan los intentos.
- Guarda anti-solapamiento para que dos refrescos no se ejecuten en paralelo (refresco inicial y periódico comparten la misma protección).
- Renombre de la propiedad `pokemon.api.refresh-on-startup` a `pokemon.api.refresh-enabled`, que gobierna tanto el refresco inicial como el periódico; nuevas propiedades `refresh-interval`, `max-attempts` e `initial-backoff` en `PokemonProperties.Api` y `application.yml`. **BREAKING** para la configuración (clave renombrada; solo afecta a quien la sobreescriba, en particular los tests `@SpringBootTest` que la desactivan para hermeticidad).
- Sin cambios en la API REST ni en el comportamiento de arranque: el snapshot empaquetado sigue sirviendo de inmediato y el arranque nunca falla por la PokeAPI.

## Capabilities

### New Capabilities

<!-- Ninguna: el refresco periódico extiende un comportamiento ya cubierto por la capacidad existente. -->

### Modified Capabilities

- `pokemon-service`: se añaden requisitos de refresco periódico del catálogo (sin reinicio, sin ejecuciones solapadas) y de reintentos con backoff en el refresco, conservando el último catálogo bueno ante fallos; el refresco inicial tras el arranque se mantiene.

## Impact

- Código: `pokemon/adapter/out/catalog/PokemonDataLoader` (reintentos y guarda), nuevo `pokemon/adapter/out/scheduling/PokemonCatalogRefreshJob`, `PokemonProperties` y `application.yml`.
- Tests: `PokemonDataLoaderTest` (reintentos y guarda), nuevo test del job, y renombre del flag en 8 tests `@SpringBootTest` que hoy usan `pokemon.api.refresh-on-startup=false`.
- Sin dependencias nuevas (scheduling ya está habilitado con `@EnableScheduling`) ni cambios de frontend ni de base de datos.
- Fuera de alcance (decidido en exploración): hacer `volatile` a `typesById` y capturar `NumberFormatException` en `loadTypesById` (fixes puntuales separados), y refrescar el mapeo estático de tipos para Pokémon nuevos.
