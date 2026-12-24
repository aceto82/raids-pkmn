# Tasks

## 1. Escape del patrón en el adapter

- [x] 1.1 Añadir un helper `private static` en `GymRepositoryAdapter` que escape `\` primero y luego `%` y `_`, y envuelva el término en `%...%`; usarlo en `searchNearby` y en el `Specification` — verificar que el proyecto compila (`mvn -q compile` en `backend/`).
- [x] 1.2 En el `Specification`, usar el overload `CriteriaBuilder.like(expr, pattern, '\\')` con escape explícito — verificar que compila y que `GymRepositoryAdapterTest` sigue en verde.

## 2. Cláusula ESCAPE en la JPQL de cercanía

- [x] 2.1 Añadir `ESCAPE '\'` a los predicados `like :searchPattern` de `searchNearbyWithSearch` en `GymJpaRepository` — verificar con un test de integración que la consulta se ejecuta sin error de parseo contra PostgreSQL (Testcontainers).

## 3. Tests unitarios del patrón generado

- [x] 3.1 Añadir tests en `GymRepositoryAdapterTest` para `searchNearby` con `100%` (patrón esperado `%100\%%`), `a_b` (`%a\_b%`) y `a\b` (`%a\\b%`) — verificar que los tests pasan y que el existente `"%centro%"` no cambia.

## 4. Tests de integración de la semántica literal

- [x] 4.1 Añadir escenarios en `GymControllerTest` (PostgreSQL real): `search=%` devuelve solo gimnasios con `%` literal en nombre/dirección y no todo el listado; `search=a_b` excluye un gimnasio con `axb` — verificar que los tests pasan.
- [x] 4.2 Añadir un escenario de integración combinando cercanía y `search=100%` (dentro del radio, solo coincidencia literal, orden por distancia) — verificar que el test pasa.

## 5. Verificación final

- [x] 5.1 Ejecutar la suite de tests de `backend/` (`mvn test`) y verificar 0 fallos, incluyendo `GymRepositoryAdapterTest` y `GymControllerTest`.
- [x] 5.2 Ejecutar `openspec validate escape-gym-search-wildcards --strict` y verificar que el change valida sin errores ni advertencias.

## Workflow follow-up

- Archivar el change tras la revisión, con `openspec archive escape-gym-search-wildcards`.
