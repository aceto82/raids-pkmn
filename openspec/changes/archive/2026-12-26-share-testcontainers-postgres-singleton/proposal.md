# Proposal

## Why

Las 8 clases de tests de integración del backend que necesitan PostgreSQL declaran
cada una su propio `PostgreSQLContainer` estático con `@Container`: la suite arranca,
aplica Flyway y detiene el contenedor 8 veces por ejecución de `mvn test`. Compartir
un único contenedor por ejecución elimina ese coste repetido sin cambiar el contrato
externo (sin infraestructura preconfigurada, solo Docker), siempre que el aislamiento
entre clases pase a garantizarse por limpieza de datos en vez de por contenedor nuevo.

## What Changes

- Nuevo holder de test `SharedPostgres` en `com.raids.pkmn.support`: un único
  `PostgreSQLContainer("postgres:18.0")` iniciado una vez por JVM de tests y cerrado
  al salir (sin `@Container`).
- Las 8 clases de integración (`GymControllerTest`, `LevelControllerTest`,
  `PokemonControllerTest`, `RaidControllerTest`, `RaidConfirmationJpaRepositoryTest`,
  `KeycloakSecurityConfigTest`, `SessionCookieAttributesTest`, `GymMigrationTest`)
  dejan de declarar `@Container`/`@ServiceConnection` y resuelven el datasource desde
  el contenedor compartido vía `@DynamicPropertySource`.
- Nuevo limpiador de datos de test (snapshot de gimnasios sembrados en `@BeforeEach`,
  borrado de `raid_confirmation`, `raid` y gimnasios no sembrados en `@AfterEach`),
  aplicado a las clases que escriben en la base (`GymControllerTest`,
  `RaidControllerTest`); las de solo lectura no lo necesitan.
- La frescura de la base pasa a ser *por ejecución* (`mvn test`), no por clase: Flyway
  aplica las migraciones una vez por ejecución y el catálogo sembrado se preserva
  entre clases. Esto modifica requisitos de la spec `backend-testing`.
- Sin cambios en código de producción, en la API ni en dependencias del `pom.xml`
  (Testcontainers ya está declarado).

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo del sistema, solo cambia cómo la
     suite de tests comparte el contenedor efímero. -->

### Modified Capabilities

- `backend-testing`: las migraciones Flyway se aplican sobre una base fresca una vez
  por ejecución de la suite (no en cada arranque de clase de test) y el aislamiento
  entre clases se garantiza con limpieza de datos, no con un contenedor por clase.
  El requisito de base limpia entre ejecuciones consecutivas se mantiene.

## Impact

- Afectados: solo tests de integración del backend (`backend/src/test/java/**`) y la
  spec `backend-testing`. No se toca `backend/src/main`, ni endpoints, ni CI.
- Riesgo principal: tests que asumen el catálogo sembrado "exacto" (conteos de
  `totalElements`, `findAll().get(0)`) deben seguir pasando con datos residuales de
  otras clases; el limpiador de datos y la verificación de dos ejecuciones
  consecutivas lo cubren.
- El informe `revisiones/2026-12-23-informe-revision-backend.md` (hallazgo 13)
  contaba 9 clases; la revisión actual confirma 8.
