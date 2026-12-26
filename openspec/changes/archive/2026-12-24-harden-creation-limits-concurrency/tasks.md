# Tasks

## 1. Lock de creación en el puerto y adapter de raids

- [x] 1.1 Añadir `lockCreationLimitForUser(String username)` al puerto `RaidRepository` y su implementación en `RaidRepositoryAdapter` con la query nativa `SELECT pg_advisory_xact_lock(1, hashtext(:username))` en `RaidJpaRepository` — verificar que el proyecto compila (`mvn -q compile` en `backend/`).
- [x] 1.2 Invocar el lock en `RaidWriteService.create` justo antes del conteo de raids activas — verificar que `RaidWriteServiceTest` sigue en verde (con el puerto mockeado).

## 2. Lock de creación en el puerto y adapter de gimnasios

- [x] 2.1 Añadir `lockCreationLimitForUser(String username)` al puerto `GymRepository` y su implementación en `GymRepositoryAdapter` con la query nativa `SELECT pg_advisory_xact_lock(2, hashtext(:username))` en `GymJpaRepository` — verificar que el proyecto compila.
- [x] 2.2 Invocar el lock en `GymWriteService.create` justo antes del conteo diario — verificar que `GymWriteServiceTest` sigue en verde (con el puerto mockeado).

## 3. Tests de concurrencia (raids)

- [x] 3.1 Añadir un test de concurrencia en `RaidControllerTest` (PostgreSQL real): con 19 raids activas del usuario, dos peticiones de creación válidas lanzadas a la vez con barrera de arranque producen exactamente un HTTP 201 y un HTTP 409 — verificar que el test pasa de forma repetida.
- [x] 3.2 Añadir un test de concurrencia con dos usuarios distintos creando a la vez (cada uno bajo su límite) que verifica dos HTTP 201 — verificar que el test pasa.

## 4. Tests de concurrencia (gimnasios)

- [x] 4.1 Añadir un test de concurrencia en `GymControllerTest` (PostgreSQL real): con 19 gimnasios creados hoy por el usuario, dos peticiones de creación válidas lanzadas a la vez producen exactamente un HTTP 201 y un HTTP 429 — verificar que el test pasa de forma repetida.
- [x] 4.2 Añadir un test de concurrencia con dos usuarios distintos creando a la vez (cada uno bajo su límite diario) que verifica dos HTTP 201 — verificar que el test pasa.

## 5. Verificación final

- [x] 5.1 Ejecutar la suite de tests de `backend/` (`mvn test`) y verificar 0 fallos, incluyendo los tests de concurrencia y los de los write services.
- [x] 5.2 Ejecutar `openspec validate harden-creation-limits-concurrency --strict` y verificar que el change valida sin errores ni advertencias.

## Workflow follow-up

- Archivar el change tras la revisión, con `openspec archive harden-creation-limits-concurrency`.
