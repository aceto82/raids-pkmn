# Design

## Context

Motivación y alcance en `proposal.md`. Estado actual: 8 clases de integración
declaran `static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.0")`
con `@Container` (6 vía `@ServiceConnection`, 2 vía `@DynamicPropertySource`), de modo
que el contenedor arranca y se detiene una vez por clase. No hay configuración de
Surefire en el `pom.xml`: `forkCount=1`, una única JVM para toda la suite. El esquema
tiene 4 tablas — `gym`, `nivel`, `raid` (FK a `gym` y `nivel`) y `raid_confirmation`
(FK a `raid`, `ON DELETE CASCADE`) — y el seed de migraciones deja los gimnasios con
`created_by` NULL y `status` ACTIVO. `GymControllerTest` inserta gimnasios por API y
por `JdbcTemplate` (esta última ruta deja `created_by` NULL, indistinguible del seed
por columnas) y limpia a mano en `finally`; `RaidControllerTest` usa `@Transactional`
de clase pero varios métodos con `Propagation.NOT_SUPPORTED` confirman de verdad.
La spec `backend-testing` exige base fresca entre ejecuciones y migraciones sobre el
motor real; el delta de este cambio mueve la frescura a *por ejecución*.

## Goals / Non-Goals

**Goals:**

- Un único arranque de PostgreSQL por ejecución de `mvn test`, sin tocar código de
  producción ni el `pom.xml`.
- Aislamiento entre clases garantizado por limpieza de datos, preservando el seed.
- Migración mecánica y auditable de las 8 clases, reutilizando el patrón
  `@DynamicPropertySource` ya presente en dos de ellas.

**Non-Goals:**

- Reuse entre ejecuciones locales (`withReuse(true)`): persiste estado entre runs y
  exige opt-in en `~/.testcontainers.properties`; no acelera CI.
- Ejecución paralela de tests: el limpiador asume ejecución secuencial (el estado
  actual de Surefire).
- Unificar `RaidRepositoryTest` (H2, `@DataJpaTest`) ni tocar los tests unitarios.
- Umbrales de JaCoCo, ArchUnit ni otras observaciones del hallazgo 13 del informe.

## Decisions

### 1. Holder singleton con inicialización estática, sin `@Container`

`com.raids.pkmn.support.SharedPostgres` expone `INSTANCE`, creado y arrancado en un
bloque estático; las clases no lo anotan con `@Container`, así la extensión de JUnit
no lo detiene tras la primera clase. Ryuk lo cierra al salir la JVM. Es el patrón
recomendado por la skill `java-testcontainers` (2.x) para "un contenedor para toda la
ejecución". Alternativa descartada: campo estático en una clase base abstracta con
`@BeforeAll` — equivalente, pero obliga a heredar a las 8 clases y complica la
mezcla con `@SpringBootTest`/`@AutoConfigureMockMvc` ya declarados en cada una.

### 2. `@DynamicPropertySource` uniforme en lugar de `@ServiceConnection`

Todas las clases pasan a registrar `spring.datasource.url/username/password` desde
`SharedPostgres.INSTANCE` con un método `@DynamicPropertySource` estático. Es el
patrón que ya usan `GymMigrationTest` y `KeycloakSecurityConfigTest`, funciona con
un contenedor arrancado manualmente y elimina la dependencia de que la extensión
gestione el ciclo de vida. Alternativa considerada: mantener `@ServiceConnection`
sobre el campo compartido — menos cambios por clase, pero acopla el arranque del
contexto a la semántica de la extensión sobre un contenedor que ella no inició.

### 3. Limpieza por snapshot, solo en clases que escriben

Un limpiador de test en `com.raids.pkmn.support` (con `JdbcTemplate`): en
`@BeforeEach` captura los ids de `gym` existentes (el seed); en `@AfterEach` borra
`raid_confirmation`, `raid` y todo `gym` cuyo id no estaba en la captura. Se aplica
a `GymControllerTest` (inserciones manuales y por API, incluidas las de
`finally` ausente si un test falla) y a `RaidControllerTest` (los métodos
`NOT_SUPPORTED` confirman de verdad y el rollback de clase no los cubre).
`RaidConfirmationJpaRepositoryTest` no lo necesita: todos sus tests son
transaccionales y el rollback basta. Las clases de solo lectura (level, pokemon,
security, `GymMigrationTest`) tampoco: observan el seed y el `@AfterEach` de las
clases que escriben corre incluso cuando un test falla.

Alternativas descartadas: `TRUNCATE ... CASCADE` (borraría el seed de `gym`/`nivel`
y obligaría a re-sembrar); `DELETE FROM gym WHERE created_by IS NOT NULL` (no
distingue las inserciones de `JdbcTemplate` de `GymControllerTest`, que dejan
`created_by` NULL); mantener solo la limpieza manual actual (una aserción fallida
deja filas y contamina a las clases siguientes).

### 4. Flyway una vez por ejecución, seed preservado

Con un solo contenedor, Flyway aplica las migraciones en el primer contexto y los
contextos siguientes ven `schema_history` y no reaplican. `GymMigrationTest` sigue
validando que el catálogo precargado quedó ACTIVO, pero ya no prueba la aplicación
fresca de migraciones en cada clase — es la contrapartida aceptada del delta de
spec. El limpiador garantiza que, al ejecutarse, la tabla `gym` contiene solo el
seed (ninguna clase que escriba deja filas tras su `@AfterEach`).

## Risks / Trade-offs

- [Test nuevo que escribe sin limpiador] → Mitigation: el limpiador y su uso quedan
  documentados en el Javadoc de `SharedPostgres`; la tarea de migración revisa las
  8 clases una a una y la suite completa actúa como red.
- [Dependencia de orden si un `@AfterEach` no corre] → Mitigation: `@AfterEach`
  corre ante fallos de aserción; si la propia limpieza falla, la suite falla en voz
  alta en vez de contaminar en silencio.
- [`GymMigrationTest` con garantía más débil] → Mitigation: aceptado en el delta de
  spec; sigue probando seed + estado ACTIVO sobre Postgres real, y la aplicación de
  migraciones frescas se sigue probando en cada `mvn test` (contenedor nuevo por
  ejecución).
- [Ahorro no medido] → Mitigation: la tarea de verificación registra la duración de
  `mvn test` antes y después del cambio.

## Migration Plan

Cambio exclusivo de código de test: no hay despliegue ni migración de datos. Se
implementa en un único cambio (holder + limpiador, luego las 8 clases), se verifica
con `mvn test` completo y dos ejecuciones consecutivas, y el rollback es revertir
el commit. No se publican artefactos intermedios: si alguna clase falla con el
contenedor compartido, se corrige su limpieza antes de fusionar.
