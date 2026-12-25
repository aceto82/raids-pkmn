# Tasks

## 1. Obtención de tipos por inversión de `/type`

- [x] 1.1 Añadir en `PokemonDataLoader` la obtención del mapa `id→tipos` por inversión de `/type` (listado `GET /type` + detalle por tipo, ordenando por `slot`) y verificar con un test unitario que un fixture de `/type` produce el mapa esperado
- [x] 1.2 Tratar un mapa de tipos vacío como fallo del ciclo y verificar con un test que el refresco conserva el catálogo y los tipos anteriores

## 2. Reemplazo conjunto catálogo + tipos

- [x] 2.1 Hacer que el refresco construya catálogo y mapa de tipos en variables locales y solo asigne ambos campos `volatile` al completar el ciclo, y verificar con un test que un id nuevo obtiene sus tipos tras el refresco
- [x] 2.2 Verificar con un test que un fallo en los tipos (listado de Pokémon correcto) conserva tanto el catálogo como el mapa de tipos anteriores tras agotar los reintentos
- [x] 2.3 Verificar con un test que un id ausente del union de `/type/*` se sirve con lista de tipos vacía y el refresco tiene éxito

## 3. Integración y verificación

- [x] 3.1 Adaptar los tests existentes de refresco (`PokemonDataLoaderTest`, `PokemonCatalogRefreshJobTest`) al nuevo mock de `/type/*` y verificar que `PokemonDataLoaderTest` y `PokemonCatalogRefreshJobTest` pasan en verde
- [x] 3.2 Ejecutar `openspec validate refresh-pokemon-types-from-pokeapi --strict` y verificar que el change valida sin errores
- [x] 3.3 Ejecutar la suite backend (`mvn test` en `backend/`) y verificar que no hay regresiones en las features `pokemon` y `raid`
