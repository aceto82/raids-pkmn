# Tasks

## 1. PokeApiClient (fetch + reintento de ciclo)

- [x] 1.1 Crear `PokeApiClient` en `adapter/out/catalog/` con `fetchCatalog() → List<Pokemon>`: paginación de `/pokemon`, inversión de `/type` ordenada por `slot`, `extractId` y derivación de sprites; verificar que compila y que `PokeApiClientTest` (1.2) pasa
- [x] 1.2 Crear `PokeApiClientTest` con `MockRestServiceServer`: éxito con paginación y tipos por slot, id ausente del union de tipos, catálogo vacío y mapa de tipos vacío como fallo, fallo transitorio recuperado por reintento y fallo definitivo que propaga la excepción; verificar que la suite del cliente pasa
- [x] 1.3 Mover el reintento de ciclo completo (backoff exponencial, `sleepInterruptibly`, `maxAttempts`/`initialBackoff` desde `PokemonProperties`) y la construcción del `RestClient` al cliente, con constructor público `(PokemonProperties, RestClient)` para tests; verificar que los tests de reintento de 1.2 pasan con backoff de test

## 2. PokemonDataLoader reducido a snapshot + estado en memoria

- [x] 2.1 Reescribir `PokemonDataLoader` para inyectar `PokeApiClient`: conservar `load()`/`loadSnapshot()` y los records de snapshot, `refreshFromPokeApi()` con guarda `AtomicBoolean` y swap atómico de `volatile pokemons`, y `refreshAfterStartup()` en thread virtual; verificar que el proyecto compila
- [x] 2.2 Reescribir `PokemonDataLoaderTest` sin HTTP: snapshot sin red, refresco con cliente stub (éxito reemplaza, fallo conserva), y guarda anti-solape con cliente bloqueante en `CountDownLatch`; verificar que la suite del loader pasa
- [x] 2.3 Eliminar del loader los records `PokeApi*`, `PokeApiTypeSlot`, `fetchPokemonRefs`, `fetchTypesFromPokeApi`, `toPokemonInfo`, `extractId` y `buildRestClient`; verificar con `grep` que ningún código de producción restante referencia tipos PokeAPI desde el loader

## 3. Job periódico fuera del hilo del scheduler

- [x] 3.1 Cambiar `PokemonCatalogRefreshJob.refreshCatalog()` para despachar `refreshFromPokeApi()` en un thread virtual tras verificar `refreshEnabled`; verificar que el proyecto compila
- [x] 3.2 Actualizar `PokemonCatalogRefreshJobTest` con cliente stub: refresco aplicado tras polling acotado sobre `getPokemons()` y, con `refreshEnabled=false`, catálogo snapshot intacto y cliente no invocado; verificar que la suite del job pasa

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa de `pokemon` (`PokeApiClientTest`, `PokemonDataLoaderTest`, `PokemonCatalogRefreshJobTest`, `PokemonCatalogAdapterTest`, `PokemonReadServiceTest`, `PokemonControllerTest`, `PokemonPropertiesValidationTest`) y verificar que pasa en verde
- [x] 4.2 Ejecutar la suite completa del backend y verificar que pasa en verde (sin regresiones fuera de la feature `pokemon`)
