# Proposal

## Why

`PokemonDataLoader` (362 líneas) mezcla tres responsabilidades: carga del snapshot
empaquetado, cliente HTTP paginado de la PokeAPI (listado, inversión de tipos,
mapeo a dominio) y orquestación del refresco (guarda anti-solape, reintentos con
backoff, reemplazo atómico). Además, el refresco periódico ejecuta HTTP y
`Thread.sleep` en el hilo del scheduler, bloqueándolo durante los reintentos.
Conviene extraer un cliente dedicado y sacar el refresco del hilo programado
antes de que la clase crezca más o se agreguen otros jobs.

## What Changes

- Nuevo `PokeApiClient` en `adapter/out/catalog/`: único responsable de la
  PokeAPI. Expone `fetchCatalog() → List<Pokemon>`, que obtiene el listado
  paginado de `/pokemon`, reconstruye el mapa id→tipos invirtiendo `/type`
  (ordenado por `slot`), deriva las URLs de sprites desde el id y mapea a
  dominio. Reintenta el **ciclo completo** con backoff exponencial
  (`maxAttempts`/`initialBackoff`) dentro del cliente; ante un fallo definitivo
  lanza la excepción y no devuelve un catálogo parcial.
- `PokemonDataLoader` reducido a: carga del snapshot empaquetado al arrancar,
  guarda anti-solape, reemplazo atómico del catálogo en memoria
  (`volatile List<Pokemon>`) y disparadores de refresco. Delega el refresco en
  `PokeApiClient.fetchCatalog()`; si el cliente falla tras sus reintentos,
  conserva el catálogo anterior y loguea un warning, sin cambiar el
  comportamiento observable.
- `PokemonCatalogRefreshJob` despacha el refresco en un thread virtual en vez
  de ejecutarlo en línea en el hilo del scheduler (mismo patrón que el
  refresco inicial tras el arranque), de modo que el HTTP y el backoff queden
  fuera del scheduler.
- Reubicación de los tests: los de HTTP (`MockRestServiceServer`) pasan a
  `PokeApiClientTest`; `PokemonDataLoaderTest` conserva snapshot, guarda y
  swap atómico, y `PokemonCatalogRefreshJobTest` cubre el despacho asíncrono.
- Sin cambios de API REST, de configuración (`pokemon.api.*` se conserva) ni de
  comportamiento: el spec `pokemon-service` ya cubre todo el comportamiento
  afectado (todo-o-nada, reintento del ciclo, no solape, fallback al snapshot).

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: ninguna requirement de comportamiento cambia; la extracción es
un refactor interno del adapter de salida. Por eso el change declara
`skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- **Backend (único alcance):** `backend/src/main/java/com/raids/pkmn/pokemon/adapter/out/catalog/PokemonDataLoader.java`
  (extracción), nuevo `PokeApiClient.java` en el mismo paquete,
  `PokemonCatalogRefreshJob.java` (despacho en thread virtual) y sus tests
  (`PokemonDataLoaderTest`, `PokemonCatalogRefreshJobTest`, nuevo
  `PokeApiClientTest`). `PokemonCatalogAdapter` no cambia: sigue leyendo
  `getPokemons()` del loader.
- **Sin impacto:** frontend, endpoints REST, `application.yml`, dependencias
  Maven y demás features. El `RestClient` (base URL y timeouts) se construye
  dentro del cliente a partir de `PokemonProperties`.
