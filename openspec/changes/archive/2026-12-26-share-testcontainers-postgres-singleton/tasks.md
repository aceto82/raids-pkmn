# Tasks

## 1. Baseline

- [x] 1.1 Registrar la duración de `mvn test` en `backend/` antes del cambio y
  verificar que la suite completa pasa (verificación: salida de la ejecución
  guardada como referencia para comparar en 5.1)

## 2. Soporte compartido

- [x] 2.1 Crear `SharedPostgres` en `com.raids.pkmn.support`: singleton
  `PostgreSQLContainer("postgres:18.0")` arrancado en bloque estático, sin
  `@Container`; verificar que arranca y expone `getJdbcUrl()`/`getUsername()`/
  `getPassword()` (verificación: ejecutar una clase de test que lo use en 3.1)
- [x] 2.2 Crear el limpiador de datos de test en `com.raids.pkmn.support`
  (snapshot de ids de `gym` en `@BeforeEach`; en `@AfterEach` borrar
  `raid_confirmation`, `raid` y `gym` no capturados) y verificar que tras un
  test que inserta un gimnasio por `JdbcTemplate` la tabla `gym` queda igual
  que antes del test (verificación: test de humo en 3.2, luego cobertura real
  en 3.3/3.4)

## 3. Clases que escriben

- [x] 3.1 Migrar `GymControllerTest` a `@DynamicPropertySource` sobre
  `SharedPostgres.INSTANCE` (quitar `@Container`/`@ServiceConnection`/
  `@Testcontainers`) y verificar que la clase pasa sola con
  `mvn -Dtest=GymControllerTest test`
- [x] 3.2 Aplicar el limpiador de datos a `GymControllerTest` (`@BeforeEach`/
  `@AfterEach`) y verificar que la clase pasa y no deja gimnasios residuales
  tras un test fallido forzado temporalmente (revertir el fallo antes de
  commitear)
- [x] 3.3 Migrar `RaidControllerTest` a `@DynamicPropertySource` sobre
  `SharedPostgres.INSTANCE` y verificar que la clase pasa sola
- [x] 3.4 Aplicar el limpiador de datos a `RaidControllerTest` y verificar que
  la clase pasa, incluidos los métodos `Propagation.NOT_SUPPORTED` con
  escrituras concurrentes
- [x] 3.5 Migrar `RaidConfirmationJpaRepositoryTest` a
  `@DynamicPropertySource` sobre `SharedPostgres.INSTANCE` (sin limpiador: el
  rollback transaccional basta) y verificar que la clase pasa sola

## 4. Clases de solo lectura

- [x] 4.1 Migrar `LevelControllerTest`, `PokemonControllerTest`,
  `KeycloakSecurityConfigTest` y `SessionCookieAttributesTest` a
  `@DynamicPropertySource` sobre `SharedPostgres.INSTANCE` y verificar que
  cada clase pasa sola
- [x] 4.2 Migrar `GymMigrationTest` al holder compartido (unificar el import
  `org.testcontainers.containers.PostgreSQLContainer` con el resto) y
  verificar que la clase pasa sola

## 5. Verificación

- [x] 5.1 Ejecutar `mvn test` completo en `backend/` y verificar que pasa y
  que el contenedor se arranca una sola vez; comparar la duración con el
  baseline de 1.1
- [x] 5.2 Ejecutar `mvn test` dos veces seguidas y verificar que ambas pasan
  (escenario "Aislamiento entre ejecuciones" de la spec `backend-testing`)
- [x] 5.3 Verificar que no queda ninguna declaración `new PostgreSQLContainer`
  ni `@Container` en `backend/src/test` fuera de `SharedPostgres`, y que no
  se tocó `backend/src/main` ni el `pom.xml` (verificación: `grep` + `git diff --stat`)

## Workflow follow-up

- Archivar el cambio una vez satisfechos los requisitos de revisión del proyecto.
