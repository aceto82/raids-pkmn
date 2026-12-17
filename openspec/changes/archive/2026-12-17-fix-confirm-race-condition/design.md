# Design

## Context

Ver `proposal.md` — Why para la motivación (hallazgo B4 del informe consolidado).
Estado actual que moldea el enfoque:

- `RaidService.confirm` (`backend/src/main/java/com/raids/pkmn/raid/service/RaidService.java`)
  hace check-then-act: `existsByRaidIdAndUsername` → `save(new RaidConfirmation(...))`.
- `RaidConfirmation` usa `@IdClass(RaidConfirmationId.class)` con ids asignados (no
  generados): Spring Data la trata como "no nueva" y `save` ejecuta `merge`, que agenda
  el INSERT sin emitirlo. La violación de PK estalla en el **auto-flush que provoca la
  primera query de `toResponse`** (`countByRaidId`), no en el `save`.
- Ningún `@RestControllerAdvice` (`GymExceptionHandler`, `RaidExceptionHandler`,
  `PokemonExceptionHandler`) cubre `DataIntegrityViolationException` → 500 genérico.
- La unicidad `(raid_id, username)` ya está garantizada por la PK de `raid_confirmation`
  (`V3__create_raid_tables.sql`); el esquema no necesita cambios.
- Desde el change `fix-sse-events-after-commit` (B3), los eventos se publican con
  `ApplicationEventPublisher` y se difunden solo tras el commit vía
  `RaidEventListener` (`AFTER_COMMIT`). El payload (`RaidEvent.attendanceChanged`) se
  construye dentro de la transacción.
- Stack PostgreSQL-only: migraciones Flyway con `TIMESTAMPTZ`, tests de integración con
  Testcontainers (`RaidControllerTest`), y un slice `@DataJpaTest` sobre H2
  (`RaidRepositoryTest`) que **no soporta `ON CONFLICT`**.

## Goals / Non-Goals

**Goals:**

- `confirm` idempotente y libre de carreras bajo concurrencia real: dos confirmaciones
  concurrentes del mismo usuario → ambas 200, conteo +1 una sola vez, un único evento
  `raid_attendance_changed`.
- Confirmar una raid que el creador elimina a mitad de vuelo → 404 (no 500), coherente
  con el escenario "Confirmar raid inactiva o inexistente" del spec.
- Semántica de eventos intacta: el evento se publica solo cuando la fila se inserta de
  verdad, y se difunde tras el commit (mecanismo B3 existente).

**Non-Goals:**

- Cambios en el payload de los eventos SSE (p. ej. añadir `confirmedByMe` para resolver
  la refrescura en otros dispositivos: issue menor independiente).
- Heartbeat/timeout del stream SSE (otro hallazgo del informe).
- `unconfirm` (el DELETE ya es atómico y devuelve filas afectadas) y `create` (PK UUID
  aleatoria, sin carrera posible).
- Unificación de los exception handlers (hallazgo importante #3 del informe).

## Decisions

### D1. Insert atómico con `ON CONFLICT DO NOTHING` (query nativa) en vez de check-then-act

Nuevo método en `RaidConfirmationJpaRepository`:

```java
@Modifying
@Query(value = """
        INSERT INTO raid_confirmation (raid_id, username, confirmed_at)
        VALUES (:raidId, :username, :confirmedAt)
        ON CONFLICT (raid_id, username) DO NOTHING
        """, nativeQuery = true)
int insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt);
```

`confirm` deriva `newlyConfirmed` de `insertIfAbsent(...) == 1`. Una sola sentencia,
atómica a nivel de BD, sin ventana entre check y act.

**Alternativas descartadas:**

- *Capturar `DataIntegrityViolationException` dentro del servicio* (primera opción del
  informe): la excepción llega en el flush (auto-flush o commit); para entonces la
  transacción ya está marcada rollback-only y el `EntityManager` queda en estado
  inconsistente — capturar dentro del `@Transactional` no es fiable con JPA. Habría que
  capturar fuera de la transacción (controller) o usar `noRollbackFor`, ambas frágiles.
  Se descarta para el caso PK.
- *Lock pesimista sobre la fila de `raid`* (`SELECT ... FOR UPDATE` en
  `requireActiveRaid`): serializaría **todas** las confirmaciones de una misma raid
  (usuarios distintos bloqueándose entre sí) con contention en raids populares, sin
  aportar nada que la PK no garantice ya.
- *Retry (`@Retryable`)*: dependencia extra, latencia y complejidad para un problema que
  resuelve una sentencia atómica.

**Detalles de la decisión:**

- Target de conflicto explícito `(raid_id, username)` en vez de `DO NOTHING` ciego:
  documenta la intención y no silenciaría futuros conflictos distintos.
- Efecto colateral útil: cuando `inserted == 0`, la conflicto implica que la fila
  `(raid_id, username)` ya existía; la sentencia insert **sincroniza** con la transacción
  concurrente (espera su desenlace), de modo que las lecturas posteriores de `toResponse`
  (snapshot nuevo bajo READ COMMITTED) ven la fila commiteada y el `confirmedByMe` de la
  respuesta es correcto incluso en el caso de carrera.
- `confirmed_at` se pasa explícitamente desde el servicio (`OffsetDateTime.now()`), como
  hoy; el `DEFAULT now()` de la columna queda como respaldo.
- Específico de PostgreSQL: aceptable porque el proyecto ya lo es (Flyway, Testcontainers,
  tipos Postgres). Se documenta en el javadoc del método.

### D2. Carrera hermana FK→404 con catch acotado en el servicio

Si el creador borra la raid entre `requireActiveRaid` y el insert, la FK de
`raid_confirmation.raid_id` viola y lanza `DataIntegrityViolationException` (`ON CONFLICT`
no cubre violaciones de FK). `confirm` captura **solo alrededor de `insertIfAbsent`** y
relojea `RaidNotFoundException` (el handler existente traduce a 404 con mensaje
descriptivo):

```java
try {
    inserted = confirmationRepository.insertIfAbsent(raidId, username, OffsetDateTime.now());
} catch (DataIntegrityViolationException ex) {
    throw new RaidNotFoundException(raidId);
}
```

La transacción hace rollback de todos modos (RuntimeException) y la sesión queda
irrecuperable, pero como se aborta la operación no importa. El catch **no** se generaliza
a un handler global de `DataIntegrityViolationException`: eso convertiría todos los
errores de integridad en 4xx y taparía bugs (esa unificación es el hallazgo #3,
fuera de alcance). En esta tabla las únicas constraints son la PK (cubierta por
`ON CONFLICT`) y la FK a `raid`, así que cualquier `DataIntegrityViolationException` de
esta sentencia equivale de facto a "la raid ya no existe".

### D3. `existsByRaidIdAndUsername` se conserva

Sigue usándose en `toResponse` (`confirmedByMe`) y en `listActive` (marcador en lote
`findByRaidIdInAndUsername`). El fix solo lo saca del camino de decisión de `confirm`.

### D4. Estrategia de tests

- **Repositorio (PostgreSQL efímero):** el slice H2 de `RaidRepositoryTest` no soporta
  `ON CONFLICT`, así que el test de `insertIfAbsent` (primera llamada → 1, segunda → 0)
  va contra Testcontainers, reutilizando el patrón `@SpringBootTest` +
  `@ServiceConnection` de `RaidControllerTest` (o una clase de corte equivalente ya
  establecida en el proyecto).
- **Servicio (mocks):** adaptar `confirmActiveRaidSavesConfirmationAndBroadcastsAttendance`
  (stub de `insertIfAbsent` → 1; verifica evento) y
  `confirmWhenAlreadyConfirmedDoesNotDuplicateNorBroadcast` (stub → 0; verifica que no se
  publica evento); nuevo test: `insertIfAbsent` lanza `DataIntegrityViolationException` →
  se propaga `RaidNotFoundException`.
- **Controller:** `confirmTwiceDoesNotDoubleCount` (Postgres real, dos peticiones
  secuenciales) pasa a ejercitar de punta a punta la ruta de 0 filas; no requiere cambios.
- **Concurrencia real (opcional):** test con dos hilos y barrera sobre PostgreSQL
  (ambas peticiones 200, conteo +1 una sola vez). Determinable pero exige transacciones
  independientes de la del test y limpieza manual de las filas commiteadas por los hilos;
  si resulta frágil en CI se documenta y se deja fuera — la garantía la da la sentencia,
  no el test.

## Risks / Trade-offs

- [Query nativa específica de PostgreSQL] → El proyecto ya es PostgreSQL-only en
  migraciones, tests y tipos; el slice H2 no ejercita este método. Mitigación: javadoc
  en el repositorio dejéndolo constar.
- [`@Modifying` nativo + lecturas JPA posteriores en la misma transacción] →
  read-your-writes está garantizado dentro de la transacción; no se necesita
  `clearAutomatically`/`flushAutomatically` porque el persistence context no mantiene
  copia gestionada de la confirmación insertada.
- [El catch FK→404 podría enmascarar otro error de integridad] → En esta sentencia las
  únicas constraints son PK (resuelta por `ON CONFLICT`) y FK a `raid`; cualquier otra
  violación es teórica. El javadoc del método documenta la premisa.
- [Tests que asumen el flujo antiguo] → Los dos tests de servicio mencionados en
  D4 se adaptan; los de controller no dependen del mecanismo interno.
- [Riesgo de datos] → Ninguno: no hay migración ni cambio de esquema; un rollback a la
  versión anterior restaura el check-then-act sin efecto en los datos.
