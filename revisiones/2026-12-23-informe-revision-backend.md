# Informe de revisión backend — 2026-12-23

Revisión **únicamente de `backend/`** (sin tocar `frontend/`, E2E ni documentación),
centrada en deuda técnica y malas prácticas, siguiendo las buenas prácticas de
`AGENTS.md` y los skills del repo (`java-springboot`,
`707-technologies-hexagonal-architecture`, `hexagonal-architecture`).

**Alcance y método:** inspección estática del código (estructura, imports, capas,
configuración, migraciones, tests). **No se ejecutó el build ni la suite de tests**
para no alterar `target/`; las cifras de tests/cobertura proceden de los reportes
Surefire y JaCoCo previos ya presentes en `backend/target/`. No se modificó ningún
archivo durante la revisión.

## Estado general

El backend está **en muy buen estado**. La arquitectura hexagonal-lite está bien
aplicada (puertos en `application/port/out`, adapters como únicos conocedores de
Spring Data/JPA/web, comandos en lugar de DTOs web en los servicios), los eventos
SSE se difunden tras commit (`@TransactionalEventListener` con
`AFTER_COMMIT`), las confirmaciones son atómicas con `ON CONFLICT DO NOTHING`,
la validación vive en el borde web y la desactivación de CSRF en `/api/**` está
documentada y justificada. No hay `TODO`/`FIXME`/`HACK` en el código.

Los reportes previos en `target/` muestran **247 tests, 0 fallos, 0 errores** y
**91% de cobertura de líneas** (92% de instrucciones, 70% de ramas). La deuda
encontrada es mayormente de **mantenibilidad y casos borde**, no estructural: no
se detectaron hallazgos críticos de seguridad ni violaciones graves de la
dirección de dependencias (salvo el punto P1.2).

## P1 — Corregir pronto

### 1. Posible NPE en `listActiveNearby` + cálculo duplicado de distancia

`raid/application/RaidReadService.java:119-127`: el comparador usa
`comparingDouble(raid -> distanceKm(...))`, pero `distanceKm` devuelve `null` si
el gimnasio no se resolvió (`:137-143`) y el unboxing lanzaría NPE → 500.
Además la distancia se recalcula en el `toMap` y de nuevo en cada comparación
del sort.

**Sugerencia:** ordenar por el `distanceKmByRaid` ya calculado (con fallback
`Double.MAX_VALUE`/filtrando no resueltos) y reutilizar el mapa.

### 2. `LevelDirectoryAdapter` rompe el patrón de los otros directorios

`raid/adapter/out/directory/LevelDirectoryAdapter.java:26-40` delega directo en
`LevelJpaRepository` (entidad + `existsById`), mientras `GymDirectoryAdapter` y
`PokemonDirectoryAdapter` delegan en los `*ReadService` de su feature.
Consecuencia: `exists`/`findById`/`findAllByIds` **ignoran el estado activo**
(`'A'`, filtrado solo en `LevelRepositoryAdapter.findActiveLevels`), así que
una raid puede referenciar un nivel inactivo.

**Sugerencia:** pasar por `LevelReadService` (añadiendo `exists`/`findById`/
`findAllByIds` activos) o documentar por qué `level` es excepción.

### 3. Wildcards `LIKE` sin escapar en la búsqueda de gimnasios

`gym/adapter/out/persistence/GymRepositoryAdapter.java:86,134-137`: el patrón se
construye como `"%" + search + "%"` sin escapar `%`/`_`. Una búsqueda `%`
devuelve todo (y `_` actúa como comodín).

**Sugerencia:** escapar `\`, `%` y `_` y usar `ESCAPE '\'` en la query JPQL y en
el `Specification`.

### 4. Límites anti-spam con check-then-act (race bajo concurrencia)

`RaidWriteService.java:77-80` (20 raids activas/usuario) y
`GymWriteService.java:56` (20 gimnasios/día): contar y luego insertar no es
atómico; peticiones concurrentes pueden superar el límite.

**Sugerencia:** si se considera garantía y no solo anti-spam blando, usar
bloqueo pesimista/serializable o constraint; si es blando, documentarlo como
tal (hoy los comentarios dicen "anti-spam").

## P2 — Deuda técnica

| # | Hallazgo | Evidencia |
|---|---|---|
| 5 | `Clock` no inyectado en `Raid*Service` (usan `OffsetDateTime.now()` en 6 sitios), a diferencia de `GymWriteService` que sí lo inyecta → tests de ventanas temporales frágiles. | `RaidReadService.java:74,108`, `RaidWriteService.java:69,120,173,188` |
| 6 | Dominios anémicos: constructores de `Raid`/`Gym` sin invariantes; toda la validación vive en el borde web. `bossTypes` no valida elementos (`@Size(max=2)` solo en la lista) ni normaliza duplicados/blancos antes del CSV. | `raid/domain/Raid.java:76-95`, `gym/domain/Gym.java:59-72`, `RaidCreateRequest.java:32` |
| 7 | `size=0` aceptado (`@Min(0)`) devuelve página vacía con `totalElements > 0` y `totalPages = 0` — contrato inconsistente. | `RaidController.java:81`, `GymController.java:73`, `PokemonController.java:41`, `RaidReadService.java:129` |
| 8 | Duplicación: `splitTypes` idéntico en `RaidReadService` y `RaidWriteService`; tres records `*Page` casi idénticos; `RaidResponseAssembler.gymResponse` hardcodea `GymStatus.ACTIVO` y `null`s de autor/fecha. `GymController.listByStatus` usa nombres fully-qualified inline, `var` y un loop por estado sin paginar. | `RaidReadService.java:187`, `RaidWriteService.java:208`, `RaidResponseAssembler.java:42-47`, `GymController.java:111-122` |
| 9 | SSE en memoria de instancia única (documentado) pero `broadcast`/`heartbeat` son síncronos y bloqueantes en el hilo del request/scheduler: un cliente lento puede retrasar la difusión a los demás. Sin límite de suscriptores ni backpressure. | `RaidEventStreamRegistry.java:55-83` |
| 10 | `PokemonDataLoader`: refresco **solo al arranque** (el catálogo queda obsoleto hasta reiniciar), sin reintento/backoff; `typesById` no es `volatile` (a diferencia de `pokemons`); `loadTypesById` no captura `NumberFormatException` de `Long.valueOf(key)`. | `PokemonDataLoader.java:64-65,142-151,190-202` |
| 11 | Cargas en memoria sin cota: `cleanupExpired` materializa todos los ids expirados; `listActiveNearby` carga todo el radio; `findAllByStatus`/`findByCreatedBy` sin paginar. Aceptable hoy, frágil si crece el volumen. | `RaidWriteService.java:172-182`, `RaidReadService.java:113`, `GymController.java:111-122` |
| 12 | Config sin fail-fast: `SecurityProperties`/`PokemonProperties` sin `@Validated`; `ReturnUrlFilter` no protege `allowedOrigins == null`; CORS con `allowedHeaders: ["*"]` + credenciales. | `SecurityProperties.java:22`, `ReturnUrlFilter.java:37-46`, `KeycloakSecurityConfig.java:149` |
| 13 | Tests: 9 clases con su propio `PostgreSQLContainer` estático (sin contenedor compartido/singleton) → suite lenta; JaCoCo solo genera reporte, **sin umbral** en el pom; sin ArchUnit ni checkstyle/spotbugs. Sin test directo: `RaidCleanupJob` (paquete `scheduling` al 50%), entidad `Raid`, `HomeController`, adapters delegantes (`RaidRepositoryAdapter`, `RaidEventListener`…). | `pom.xml` (solo `prepare-agent`/`report`), tests `*Test.java:36` (p. ej. `GymControllerTest`) |

## P3 — Opcional / higiene

- **Sin OpenAPI ni `ProblemDetail`**: el `ErrorResponse {status, message}` propio
  funciona con el frontend, pero documentar el contrato o migrar a
  `ProblemDetail` lo haría más estándar. `GlobalExceptionHandler` solo devuelve
  el primer error de validación.
- **Headers de seguridad no explícitos**: no hay `headers()` en
  `KeycloakSecurityConfig` — verificar que los defaults de Spring Security 7
  cubran lo necesario (HSTS solo tiene sentido detrás de HTTPS).
- **Actuator solo `health`** (sin métricas): correcto para la escala actual;
  revisitar si se despliega con más de una instancia (también entonces SSE y
  `RaidCleanupJob` necesitarían coordinación).
- **`@EnableScheduling` en la clase principal** en vez de una `@Configuration`
  dedicada (recomendado por la skill para slices de test).
- **Doc obsoleta**: `Gym.java` y `V3__create_raid_tables.sql` dicen "la
  aplicación no escribe en la base de datos", pero ya hay escritura (moderación
  de gimnasios).
- **`GymReadService` sin `@Transactional(readOnly = true)`** (inconsistente con
  `RaidReadService`); `KeycloakOidcUserService` crea un `ObjectMapper` por
  llamada; `toLowerCase()` sin `Locale.ROOT` en `PokemonCatalogAdapter`/
  `GymRepositoryAdapter` (bug latente en locales como `tr`).

## Prioridad recomendada

1. P1.1–P1.3 (arreglos pequeños, riesgo real).
2. P1.2/P1.4 (decidir si son garantía o no).
3. P2.5/P2.7/P2.8 (limpieza barata) y el resto cuando toque tocar esas áreas.
