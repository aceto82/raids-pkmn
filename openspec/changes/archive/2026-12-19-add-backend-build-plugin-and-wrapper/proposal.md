# Proposal

## Why

El punto 2 del informe de revisión 2026-12-18 (`revisiones/2026-12-18-informe-revision.md`)
sigue vigente tras revisarlo contra el código actual: `backend/pom.xml` no tiene sección
`<build>` (17 dependencias, 0 plugins), de modo que `mvn package` no genera un jar
ejecutable (falta `spring-boot-maven-plugin` con repackage), no hay métricas de cobertura
(falta JaCoCo) y no existe el wrapper `mvnw` — el README lo admite («no hay wrapper `mvnw`»,
línea 84) y el CI ejecuta el `mvn` del sistema. El cambio también desbloquea el punto 25
(estrategia de artefactos de producción): sin repackage no hay jar desplegable.

## What Changes

- **Declarar `spring-boot-maven-plugin`** en una nueva sección `<build><plugins>` del
  `pom.xml` (versión y ejecución de repackage gestionadas por el parent
  `spring-boot-starter-parent:4.1.1`): `mvn package` pasa a producir un fat jar ejecutable.
- **Añadir `jacoco-maven-plugin`** (`prepare-agent` + `report`) al ciclo de build: reporte
  de cobertura en `target/site/jacoco/` tras `mvn test`.
- **Generar el wrapper Maven** (`mvn wrapper:wrapper`): `backend/mvnw` + `backend/.mvn/`.
  `dev.sh` ya prioriza `backend/mvnw` cuando existe (líneas 27-30), así que lo usará
  automáticamente sin tocar el script.
- **Actualizar el README**: quitar la nota «no hay wrapper `mvnw`» (requisitos previos,
  línea 84) y documentar `./mvnw` para ejecutar en local y generar el jar.

Fuera de alcance:

- **Separación failsafe (`*IT`)**: la recomendación #4 del informe la omite; la suite
  (156 tests, unit + Testcontainers) es pequeña y hoy corre entera con `mvn test`. Si la
  suite crece, merece un change propio (renombrar clases de integración y ajustar CI).
- **CI usando `./mvnw`**: el requisito «CI ejecuta la suite en cada push» de la capability
  `backend-testing` nombra explícitamente `mvn test`; cambiarlo exigiría un delta de esa
  capability. Queda como follow-up opcional.
- Sin cambios de runtime, API, tests ni de CI en este change.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

(ninguna — es tooling de build y documentación: no cambia comportamiento observable del
sistema en ejecución. El change opta out de specs con `skip_specs: true`.)

## Impact

- **Backend — build**: `backend/pom.xml` (nueva sección `<build>` con spring-boot-maven-plugin
  y jacoco-maven-plugin); nuevos `backend/mvnw` y `backend/.mvn/` (wrapper).
- **Docs**: `README.md` (requisitos previos y comandos de ejecución local/empaquetado).
- **Sin cambios**: API, runtime, tests, CI (`backend-ci.yml`), `dev.sh`.
- Desbloquea el punto 25 del informe (jar ejecutable como artefacto de producción).