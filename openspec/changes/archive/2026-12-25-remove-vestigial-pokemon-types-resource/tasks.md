# Tasks

## 1. Eliminación de la carga estática de tipos

- [x] 1.1 Eliminar de `PokemonDataLoader` el campo `typesById`, `loadTypesById()`, `typesResourceLocation` y su asignación en `load()`, y verificar que el proyecto compila (`./mvnw -q compile` en `backend/`)
- [x] 1.2 Reducir `PokemonProperties.Data` a un solo componente `resource` y eliminar la clave `pokemon.data.types-resource` de `application.yml`, y verificar que el proyecto compila

## 2. Limpieza de tests y recursos

- [x] 2.1 Simplificar el helper `newLoader` de `PokemonDataLoaderTest` (sin sobrecarga por recurso de tipos), eliminar el test `loadToleratesNonNumericTypeKeysAndKeepsValidOnes` y actualizar la construcción de `PokemonProperties.Data` en `PokemonCatalogRefreshJobTest`, y verificar que `PokemonDataLoaderTest` y `PokemonCatalogRefreshJobTest` pasan en verde
- [x] 2.2 Eliminar `backend/src/main/resources/pokemon-types.json` y `backend/src/test/resources/test-pokemon-types.json`, y verificar con `grep -rn "pokemon-types\|typesResource\|loadTypesById" backend/src` que no quedan referencias (salvo menciones históricas en comentarios de changes archivados fuera de `backend/src`)

## 3. Verificación

- [x] 3.1 Ejecutar `openspec validate remove-vestigial-pokemon-types-resource --strict` y verificar que el change valida sin errores
- [x] 3.2 Ejecutar la suite backend (`./mvnw test` en `backend/`) y verificar que no hay regresiones (311 tests en verde o el conteo actualizado tras eliminar el test obsoleto)
