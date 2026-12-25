# Tasks

## 1. Endurecimiento del loader

- [x] 1.1 Marcar el campo `typesById` como `volatile` en `PokemonDataLoader` (con el mismo comentario de justificación que `pokemons`), verificando por inspección que la única escritura sigue siendo en `load()` y que `mvn -q compile` en `backend/` pasa
- [x] 1.2 Hacer que `loadTypesById` descarte por entrada las claves no numéricas con un warning (conservando las válidas) y que el `catch (IOException)` existente siga devolviendo `Map.of()` sin fallar el arranque, verificando con un test unitario nuevo en `PokemonDataLoaderTest` usando un recurso de tipos de test con claves válidas y no numéricas mezcladas

## 2. Verificación

- [x] 2.1 Ejecutar `./mvnw -q -Dtest=PokemonDataLoaderTest,PokemonCatalogRefreshJobTest test` en `backend/` y verificar que pasa en verde
- [x] 2.2 Ejecutar la suite completa del backend (`./mvnw -q verify` en `backend/`) y verificar que pasa en verde
- [x] 2.3 Verificar con `openspec validate harden-pokemon-types-loading --strict` que el change es válido
