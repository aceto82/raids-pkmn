# Tasks

## 1. Testcontainers en los tests de integración

- [x] 1.1 Añadir las dependencias de test al `backend/pom.xml`: `spring-boot-testcontainers`, `org.testcontainers:testcontainers-postgresql` y `org.testcontainers:testcontainers-junit-jupiter` (scope test, versiones gestionadas por el parent — Testcontainers 2.x renombró los módulos con el prefijo `testcontainers-`); verificar con `mvn -q test-compile` sin errores de resolución
- [x] 1.2 Migrar `RaidControllerTest` al patrón `@Testcontainers` + `@Container @ServiceConnection PostgreSQLContainer("postgres:18.0")` (design decisiones 2 y 3); verificar que la clase pasa en verde ejecutándola con `RAIDS_DB_PORT=59999` (DB de desarrollo inalcanzable: si conecta al datasource por defecto, falla de inmediato)
- [x] 1.3 Migrar los tres `@SpringBootTest` restantes (`KeycloakSecurityConfigTest`, `PokemonControllerTest`, `NivelesControllerTest`) con el mismo patrón; verificar cada uno en verde con `RAIDS_DB_PORT=59999`

## 2. Workflow de CI

- [x] 2.1 Crear `.github/workflows/backend-ci.yml`: job único en `ubuntu-latest`, `actions/setup-java` con Temurin 21, caché de `~/.m2` con clave del `pom.xml`, `mvn test`, grupo `concurrency` con `cancel-in-progress`, disparadores `push` a `main` y `pull_request` (design decisión 4); verificar que el YAML parsea (`actionlint` si está disponible, si no `python3 -c "import yaml; yaml.safe_load(...)"`)

## 3. Documentación

- [x] 3.1 Actualizar la sección de tests del README: `mvn test` requiere Docker (Testcontainers) y ya no requiere la base `db-raids` en ejecución; verificar que lo documentado coincide con el comportamiento real de la suite

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa en verde con la DB de desarrollo inalcanzable (`RAIDS_DB_PORT=59999`) y en una ejecución normal; verificar que todas las pruebas (incluidas las existentes) pasan sin regresiones

## Workflow follow-up

- Verificar tras el primer push que el workflow de CI se ejecuta y queda en verde en GitHub.
- Archivar el change (`openspec archive`) cuando se cumplan los requisitos de revisión del proyecto; el sync creará el spec principal `backend-testing`.
- Verificar el resultado archivado (specs actualizados en `openspec/specs/backend-testing/`).