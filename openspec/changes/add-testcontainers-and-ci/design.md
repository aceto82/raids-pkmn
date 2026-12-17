# Design

## Context

La suite de backend tiene tres niveles (verificado en la exploración):

- Tests unitarios puros y el corte `@WebMvcTest` de validación: sin
  infraestructura, CI-safe hoy.
- `RaidRepositoryTest` (`@DataJpaTest`): H2 con `ddl-auto=create-drop` y
  Flyway deshabilitado — no valida el SQL de las migraciones.
- Cuatro `@SpringBootTest` de contexto completo (`RaidControllerTest`,
  `KeycloakSecurityConfigTest`, `PokemonControllerTest`,
  `NivelesControllerTest`): datasource por defecto
  (`RAIDS_DB_*`, localhost:5434) → PostgreSQL de desarrollo con dataset vivo.

Restricciones y hechos verificados que moldean el enfoque:

- **H2 en todo no es viable sin tocar producción**: H2 2.3 en modo PostgreSQL
  rechaza `TIMESTAMPTZ` (V3 falla: "Unknown data type"); con
  `TIMESTAMP WITH TIME ZONE` las tres migraciones sí ejecutan (seed 87+8
  verificado), pero V3 ya está aplicada en la DB de desarrollo y reescribirla
  rompe los checksums de Flyway. Además ataría el proyecto al subconjunto SQL
  común con H2 (el arreglo `ON CONFLICT` previsto para B4 no existe en H2).
- El stack de desarrollo usa `postgres:18.0` (docker-compose).
- Docker ya es dependencia dura del desarrollo (stack completo en compose);
  los runners de GitHub lo traen preinstalado.
- El repo es privado: GitHub Actions free tier = 2.000 min/mes; un run estimado
  (~4–7 min con `mvn test`, ~3–4 con caché de Maven) cabe con margen amplio.
- `PokemonDataLoader` tiene fallback a snapshot JSON empaquetado: los tests no
  dependen de red externa.
- Spring Boot 4 documenta la integración: módulo `spring-boot-testcontainers`
  + `@ServiceConnection` en el campo del contenedor cablea el datasource
  automáticamente. El parent importa el BOM de Testcontainers **2.x**, que
  renombró los módulos con el prefijo `testcontainers-`: los artefactos son
  `testcontainers-postgresql` y `testcontainers-junit-jupiter` (no los nombres
  1.x `postgresql` y `junit-jupiter`).

Ver proposal.md para la motivación completa.

## Goals / Non-Goals

**Goals:**

- Que `mvn test` pase completo en cualquier máquina con Docker, sin base de
  datos preconfigurada.
- Cobertura de las migraciones V1–V3 sobre PostgreSQL real en cada ejecución.
- CI mínimo que ejecute la suite en push a `main` y PRs.

**Non-Goals:**

- Job de CI para el frontend (`ng test`).
- `mvnw`, jacoco y failsafe (higiene aparte).
- Cambiar `RaidRepositoryTest` (sigue en H2) ni su configuración.
- Tocar código de producción, `application.properties` o SQL de migraciones.
- Limpiar la tolerancia a "raids residuales" de `RaidControllerTest` (queda
  obsoleta con base fresca, pero es inocua).

## Decisions

1. **Híbrido: Testcontainers para los 4 tests de integración; H2 se queda en
   `RaidRepositoryTest`.** El corte de repositorio sigue siendo rápido y sin
   contenedor; los tests de contexto completo corren sobre el motor real.
   Alternativa considerada: H2 en todos los tests — descartada (requiere
   reescribir V3 ya aplicada + `flyway repair`, divergencia de dialecto
   permanente y bloqueo del arreglo `ON CONFLICT` de B4; evidencia empírica en
   Context).

2. **Imagen `postgres:18.0` para el contenedor de tests.** Paridad exacta con
   el stack de desarrollo y con lo que desplegará el proyecto; evita sorpresas
   de dialecto entre entornos. Alternativa: `postgres:16`/`17` estables —
   descartada por paridad.

3. **`@Container @ServiceConnection` declarado en cada clase de test** (patrón
   idiomatic de Boot 4, explícito y sin sutilezas de ciclo de vida). El
   contenedor levanta en ~2–4s con imagen caliente; cuatro clases implica como
   mucho cuatro arranques secuenciales (~10–15s extra), aceptable. Alternativa
   considerada: clase base abstracta con contenedor estático compartido —
   descartada por simplicidad; se revisitaría si el tiempo de arranque llegara
   a molestar. Spring puede además compartir contexto entre clases con
   configuración idéntica, reduciendo el coste real.

4. **Workflow mínimo `.github/workflows/backend-ci.yml`**: job único en
   `ubuntu-latest`, `actions/setup-java` con Temurin 21, caché de `~/.m2`
   (`actions/cache` sobre la clave del `pom.xml`), `mvn test` (no `verify`:
   aún no hay failsafe). Disparadores: `push` a `main` y `pull_request`.
   Grupo `concurrency` con `cancel-in-progress: true` para no encadenar runs
   de pushes sucesivos. Alternativa: workflow con job de frontend también —
   descartada por alcance ("mínimo"); se añadirá como change aparte.

5. **Verificación de independencia de la DB de desarrollo**: ejecutar la suite
   con `RAIDS_DB_PORT` apuntando a un puerto cerrado (p. ej. 59999). Si algún
   test conectara aún al datasource de desarrollo, fallaría de inmediato; si
   toda la suite pasa, queda probado que el contenedor es la única fuente.

6. **Sin cambios en runtime**: `application.properties` conserva los defaults
   por env (`RAIDS_DB_*`) para la aplicación; los contenedores solo afectan al
   contexto de test vía `@ServiceConnection`.

## Risks / Trade-offs

- `mvn test` pasa a requerir Docker → ya lo exigía el desarrollo (stack en
  compose); se documenta en el README para que no sorprenda.
- ~10–15s extra de arranque por contenedores en la suite local → aceptable
  frente a la corrección de obtener una base aislada y real.
- Minutos de CI: ~4–7 min/run; a 10–30 pushes/mes son 40–200 min frente a los
  2.000 del free tier → margen amplio; mitigaciones disponibles si crece
  (caché, concurrency, filtros de ruta).
- Testcontainers requiere limpiar contenedores al terminar (ryuk); en runners
  efímeros de GitHub es irrelevante, en local Docker gestiona el ciclo.
- Si una migración futura usa SQL exclusivo de Postgres, los tests lo destapan
  (ese es el objetivo); el riesgo residual es que algún test asuma
  comportamientos específicos de la dataset de desarrollo — se vigila al
  migrar cada clase.

## Migration Plan

Solo infraestructura de tests y CI: no hay migración de datos ni pasos de
despliegue. Rollback: revert del commit (la suite vuelve a exigir la DB de
desarrollo).