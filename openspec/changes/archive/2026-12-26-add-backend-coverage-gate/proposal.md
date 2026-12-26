# Proposal

## Why

El informe de revisión backend de 2026-12-23 (hallazgo #13) detectó que JaCoCo solo
genera un reporte sin umbral — la cobertura puede degradarse sin que nadie lo note —
y que tres clases de la feature `raid` no tienen test directo: `RaidCleanupJob`
(paquete `raid/adapter/out/scheduling` al 50% de instrucciones), `RaidRepositoryAdapter`
y `RaidEventListener`. Parte del hallazgo ya se cerró después del informe (contenedor
PostgreSQL singleton compartido y `RaidTest` de dominio), pero el resto sigue abierto:
sin gate, la mejora de esos paquetes no está protegida contra regresiones.

## What Changes

- **Gate de cobertura JaCoCo en `backend/pom.xml`**: nueva ejecución `check` del
  `jacoco-maven-plugin`, ligada a la fase `test` (después de `report`), con umbrales
  calibrados sobre la cobertura actual: bundle de líneas ≥ 90% y ramas ≥ 75%, y
  paquetes de dominio (`..domain..`) con líneas ≥ 85%. La clase de arranque
  (`*Application`) queda excluida. Sin cambios en el workflow de CI: `mvn test` ya
  hace cumplir el gate.
- **Test de `RaidCleanupJob`**: verificación de delegación en `RaidWriteService`
  con mock, siguiendo el patrón de `PokemonCatalogRefreshJobTest`.
- **Test de `RaidRepositoryAdapter`**: tests unitarios con mocks de
  `RaidJpaRepository` y `JdbcTemplate` que verifican la traducción de paginación a
  `Page` y la emisión de la query del advisory lock, siguiendo el patrón de
  `GymRepositoryAdapterTest`. El `RaidRepositoryTest` existente sigue probando el
  repositorio JPA crudo sobre H2; no se duplica.
- **Test de `RaidEventListener`**: verificación de la delegación en
  `RaidEventStreamRegistry` con mock, más aserción por reflexión de que el método
  mantiene `@TransactionalEventListener(phase = AFTER_COMMIT)` y
  `fallbackExecution = false`, protegiendo la garantía de difusión solo tras commit
  introducida en `fix-sse-events-after-commit`.
- Sin cambios de código de producción ni de comportamiento de la API, y sin
  ArchUnit, checkstyle ni SpotBugs: quedan fuera de este cambio por decisión
  explícita de alcance.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio endurece el contrato de verificación ya existente. -->

### Modified Capabilities

- `backend-testing`: se añaden requisitos de gate de cobertura JaCoCo y de
  cobertura directa de los jobs, adapters y listener de raids sin test; el
  requisito de CI (`mvn test`) queda reforzado porque el gate se ejecuta en la
  misma fase.

## Impact

- `backend/pom.xml`: solo se añade la ejecución `check` de JaCoCo (sin
  dependencias nuevas).
- Tres archivos de test nuevos bajo `backend/src/test/java/com/raids/pkmn/raid/`
  (`adapter/out/scheduling/RaidCleanupJobTest`, `adapter/out/persistence/
  RaidRepositoryAdapterTest`, `adapter/out/streaming/RaidEventListenerTest`).
- CI: sin cambios; el workflow `backend-ci.yml` ya ejecuta `mvn test`.
- Riesgo: el gate puede fallar si la cobertura real de la rama de trabajo baja de
  los umbrales calibrados sobre el último reporte disponible; la implementación
  debe medir la cobertura tras añadir los tests y confirmar que el gate pasa
  antes de dar el cambio por terminado.
