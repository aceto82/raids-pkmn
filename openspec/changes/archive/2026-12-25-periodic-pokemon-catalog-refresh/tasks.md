# Tasks

## 1. Configuración

- [x] 1.1 Renombrar `refreshOnStartup` a `refreshEnabled` y añadir `refreshInterval`, `maxAttempts` e `initialBackoff` en `PokemonProperties.Api`, verificando que el contexto levanta con los nuevos defaults (`true`, `6h`, `3`, `5s`) en `application.yml`
- [x] 1.2 Actualizar las 8 ocurrencias `pokemon.api.refresh-on-startup=false` en tests `@SpringBootTest` a `pokemon.api.refresh-enabled=false`, verificando con `grep -rn refresh-on-startup backend/src` que no queda ninguna referencia

## 2. Reintentos y guarda en el loader

- [x] 2.1 Añadir el bucle de reintentos con backoff exponencial (multiplicador 2, espera interrumpible que restaura el flag) alrededor de `fetchFromPokeApi()` en `refreshFromPokeApi()`, conservando el último catálogo válido al agotar los intentos, y verificar con `PokemonDataLoaderTest` (fallo 500 → éxito, y fallos en todos los intentos → snapshot intacto)
- [x] 2.2 Añadir la guarda anti-solapamiento con `AtomicBoolean` en `PokemonDataLoader` compartida por el refresco inicial y el periódico, y verificar con un test de refresco concurrente que solo una obtención se ejecuta
- [x] 2.3 Adaptar el listener de arranque a la nueva propiedad `refreshEnabled` y verificar que `PokemonDataLoaderTest` (snapshot sin red y refresco inicial) sigue en verde

## 3. Job periódico

- [x] 3.1 Crear `PokemonCatalogRefreshJob` en `pokemon/adapter/out/scheduling/` con `@Scheduled(fixedDelayString/initialDelayString = "${pokemon.api.refresh-interval:6h}")` delegando en `PokemonDataLoader.refreshFromPokeApi()`, verificando que el contexto levanta con `refresh-enabled=true` sin refrescos solapados
- [x] 3.2 Añadir `PokemonCatalogRefreshJobTest` invocando directamente el método programado contra un loader enlazado a `MockRestServiceServer`, verificando delegación y que con `refresh-enabled=false` no se refresca

## 4. Verificación

- [x] 4.1 Ejecutar la suite completa del backend (`mvn -q verify` en `backend/`) y verificar que pasa en verde, incluido el arranque hermético de los tests `@SpringBootTest` con el flag renombrado
- [x] 4.2 Verificar con `openspec validate periodic-pokemon-catalog-refresh --strict` que el change es válido
