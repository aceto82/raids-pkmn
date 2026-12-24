# Tasks

## 1. Borde web: rechazar `size=0`

- [x] 1.1 Cambiar `@Min(0)` por `@Min(1)` en el parámetro `size` de `RaidController.listActive` y añadir un test en `RaidControllerTest` que verifique `GET /api/v1/raids?size=0` → 400; verificar que el test pasa.
- [x] 1.2 Cambiar `@Min(0)` por `@Min(1)` en el parámetro `size` de `GymController.listGyms` y añadir un test en `GymControllerTest` que verifique `GET /api/v1/gyms?size=0` → 400; verificar que el test pasa.
- [x] 1.3 Cambiar `@Min(0)` por `@Min(1)` en el parámetro `size` de `PokemonController.listPokemons` y añadir un test en `PokemonControllerTest` que verifique `GET /api/v1/pokemons?size=0` → 400; verificar que el test pasa.

## 2. Limpieza de guardas `size == 0` en memoria

- [x] 2.1 Eliminar el guarda `size == 0 ? 0 : …` del cálculo de `totalPages` en `RaidReadService.listActiveNearby` (fórmula única `ceil(totalElements / size)`) y verificar que `RaidReadServiceTest` sigue en verde.
- [x] 2.2 Eliminar el guarda `size == 0 ? 0 : …` de `PokemonCatalogAdapter.totalPages` y verificar que `PokemonCatalogAdapterTest` sigue en verde.
- [x] 2.3 Verificar que no quedan guardas de `size == 0` en `backend/src/main` (`grep -rn "size == 0" backend/src/main` sin resultados) y que no queda ningún `@Min(0)` sobre `size` en controllers.

## 3. Verificación de integración

- [x] 3.1 Ejecutar la suite de tests del backend (`./mvnw test` en `backend/`) y verificar que queda en verde, sin regresiones en los listados paginados ni en el clamp a 100.
- [x] 3.2 Validar el change con `openspec validate reject-zero-page-size --strict` y verificar que no reporta errores.
