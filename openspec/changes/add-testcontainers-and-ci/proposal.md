# Proposal

## Why

Los cuatro tests `@SpringBootTest` de integración (`RaidControllerTest`,
`KeycloakSecurityConfigTest`, `PokemonControllerTest`, `NivelesControllerTest`)
arrancan la aplicación completa sin override de datasource: conectan al
PostgreSQL de desarrollo (`localhost:5434`, env `RAIDS_DB_*`) y leen del
dataset vivo del desarrollador. En CI —o en cualquier máquina sin esa base— la
suite entera falla (hallazgo B2 del informe de revisión consolidada). Además,
las migraciones V1–V3 no están cubiertas por ningún test: el único corte que
usa H2 (`RaidRepositoryTest`) genera el esquema desde las entidades con
Flyway deshabilitado. Usar H2 en todos los tests no es viable sin tocar SQL de
producción: se verificó empíricamente que H2 2.3 (modo PostgreSQL) rechaza
`TIMESTAMPTZ` (V3), y sustituirlo exigiría reescribir una migración ya aplicada
(checksums de Flyway) además de atar el proyecto al subconjunto SQL común con
H2 (p. ej. el arreglo `ON CONFLICT` previsto para B4).

## What Changes

- Añadir dependencias de test: `spring-boot-testcontainers` y Testcontainers
  (`testcontainers-postgresql` + `testcontainers-junit-jupiter`; Testcontainers
  2.x renombró los módulos con el prefijo `testcontainers-`), versiones
  gestionadas por el parent Boot 4.
- Migrar los cuatro `@SpringBootTest` a PostgreSQL efímero: `@Testcontainers`
  + `@Container @ServiceConnection` con `PostgreSQLContainer("postgres:18.0")`
  (misma imagen que el stack de desarrollo). Flyway ejecuta V1–V3 contra la
  base fresca en cada arranque: catálogo sembrado disponible y migraciones
  cubiertas sobre el motor real de producción.
- `RaidRepositoryTest` **se mantiene en H2** (corte rápido de repositorio; la
  cobertura de migraciones la dan los tests de integración con Postgres real).
- Workflow mínimo de GitHub Actions (`.github/workflows/backend-ci.yml`): job
  de backend en `ubuntu-latest` con Java 21, caché de `~/.m2`, `mvn test`;
  disparado en push a `main` y pull requests, con `concurrency` que cancela
  runs superados. Repo privado: el consumo estimado (~4–7 min/run) cabe en el
  free tier de 2.000 min/mes.
- README: actualizar la sección de tests (ya no requiere `db-raids` en
  ejecución; sí requiere Docker para Testcontainers).
- **No hay cambios de código de producción ni de SQL**: `application.properties`
  conserva los defaults por env para runtime; ninguna migración se toca.

## Capabilities

### New Capabilities

- `backend-testing`: contrato de verificación del backend — la suite de tests
  se ejecuta sin infraestructura preconfigurada (PostgreSQL efímero vía
  Testcontainers), las migraciones quedan cubiertas contra el motor real y CI
  ejecuta la suite en cada push/PR.

### Modified Capabilities

(ninguna: `local-development` gobierna `dev.sh` y `project-structure` el layout
del monorepo; ninguno de los dos cambia.)

## Impact

- **Backend** (`backend/`):
  - `pom.xml`: nuevas dependencias de test (scope test).
  - Los cuatro `@SpringBootTest`: anotaciones Testcontainers y conexión al
    contenedor en lugar del datasource de desarrollo.
  - Sin cambios en `RaidRepositoryTest`, en el código de producción ni en las
    migraciones.
- **Repo**: nuevo `.github/workflows/backend-ci.yml`; sección de tests del
  README actualizada.
- **Requisitos de ejecución**: `mvn test` pasa a requerir Docker (ya era
  dependencia dura del desarrollo: el stack completo corre en docker-compose).
- **Fuera de alcance**: job de CI para el frontend (`ng test`), `mvnw`, jacoco
  y failsafe (higiene aparte, semana 2 del informe), cambios en la tolerancia
  a "raids residuales" de `RaidControllerTest` (queda obsoleta con base fresca
  pero es inocua).