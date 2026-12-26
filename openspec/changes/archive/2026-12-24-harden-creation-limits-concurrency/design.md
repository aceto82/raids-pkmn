# Design

## Context

Ver `proposal.md` (motivo) y el hallazgo 4 de
`revisiones/2026-12-23-informe-revision-backend.md`. Ambos límites se
verifican como *check-then-act* dentro de la transacción de creación
(`@Transactional`, aislamiento por defecto `READ_COMMITTED`, sin bloqueos):

- `RaidWriteService.create`: `countByCreatedByAndRaidTimeAfter` (raids
  activas: `raidTime + 20 min > now`) y luego `save`.
- `GymWriteService.create`: `countByCreatedByAndCreatedAtBetween` (día
  calendario `America/Bogota`) y luego `save`.

El proyecto ya usa SQL específico de PostgreSQL en los adapters
(`INSERT ... ON CONFLICT DO NOTHING` en `RaidConfirmationJpaRepository`,
con Testcontainers `postgres:18.0` y migraciones Flyway), así que un
mecanismo de PostgreSQL en la capa de persistencia no introduce un motor
nuevo.

## Goals / Non-Goals

**Goals:**

- Garantizar que el límite de 20 no sea superable por creaciones
  concurrentes del mismo usuario, en ambas rutas, sin cambiar la semántica
  del conteo ni los códigos de error (409 / 429).
- Serializar solo al mismo usuario y feature: usuarios distintos (y raids
  frente a gimnasios) no se bloquean entre sí.
- Mantener la regla en los servicios de aplicación y el mecanismo en los
  adapters de salida, según la estructura hexagonal-lite de `AGENTS.md`.

**Non-Goals:**

- Cambios de API, de ventana de actividad ni de zona horaria de cuota.
- Tabla de contadores ni migración de esquema.
- Bloqueo de otras operaciones de escritura (confirmaciones, borrados,
  moderación).

## Decisions

### 1. Advisory lock transaccional por usuario, adquirido antes del conteo

Un nuevo método en cada puerto de salida (`RaidRepository`,
`GymRepository`) — por ejemplo `lockCreationLimitForUser(String username)` —
que el adapter ejecuta dentro de la transacción del servicio como:

```sql
SELECT pg_advisory_xact_lock(:featureKey, hashtext(:username))
```

con `:featureKey` distinto para raids y gimnasios (p. ej. 1 y 2), de modo
que un usuario creando una raid y un gimnasio a la vez no se bloquee a sí
mismo. El servicio lo invoca justo antes del conteo del límite. Al ser
`_xact_` el lock se libera automáticamente al commit/rollback: no hay
riesgo de locks huérfanos y no se necesita liberarlo explícitamente.

Alternativas descartadas:

- **Aislamiento `SERIALIZABLE` + reintento**: aborta también peticiones
  válidas y obliga a reintentar todo el `create` (validaciones de
  directorio, evento); más invasivo y con comportamiento observable peor.
- **Tabla de contadores por usuario**: diverge de la definición de "raid
  activa" (ventana deslizante por `raidTime`, no por creación) y exige
  mantener el contador en borrados y limpieza de retención.
- **Bloqueo pesimista sobre las filas del usuario**: con 0 filas no hay
  nada que bloquear; dos creaciones desde cero seguirían en carrera.
- **Límite blando documentado**: rechazado por decisión — las specs ya
  prometen 409/429.

### 2. El lock vive en el adapter, no en el servicio

El método del puerto es una capacidad de persistencia ("serializar la
sección de límite por usuario"); la query nativa va en el repositorio JPA
de cada feature (`RaidJpaRepository` / `GymJpaRepository`), siguiendo el
precedente de `insertIfAbsent` con `nativeQuery`. Los servicios no conocen
SQL ni PostgreSQL. Las colisiones de `hashtext` (32 bits) solo producen
serialización espuria entre usuarios distintos, nunca pérdida de
correctitud.

### 3. Tests de concurrencia contra PostgreSQL real

Los tests unitarios de los write services (mocks) verifican que el puerto
se invoca; la garantía se prueba en integración con Testcontainers:
sembrar 19 creaciones por la API, lanzar 2 peticiones concurrentes con una
barrera de arranque (`CountDownLatch`) y comprobar exactamente un éxito y
un rechazo (409/429). Un segundo escenario verifica que dos usuarios
distintos no se bloquean entre sí. Los tests deben ser deterministas: la
barrera asegura que ambas peticiones parten a la vez y el assertion es
sobre el multiset de resultados, no sobre qué petición gana.

## Risks / Trade-offs

- [La query nativa `SELECT pg_advisory_xact_lock(...)` con retorno `void`
  no se ejecuta como se espera en Spring Data JPA] → Mitigación: la tarea
  de implementación la verifica contra PostgreSQL efímero antes de marcar
  el grupo como hecho; si Hibernate la rechaza, el fallback es ejecutarla
  con `JdbcTemplate` desde el adapter (misma capa, sin tocar el puerto).
- [Flakiness del test de concurrencia] → Mitigación: barrera de arranque,
  aserción sobre el conjunto de resultados (1 éxito + 1 rechazo) y no sobre
  el orden; ejecutar la clase completa en la suite final.
- [Contención si un usuario hace muchas creaciones legítimas en paralelo]
  → Mitigación: la serialización es solo por usuario y el lock se mantiene
  durante el `create`, que es rápido; el límite es anti-spam, no un flujo
  de alta concurrencia esperada.

## Migration Plan

Sin migración de datos ni de configuración. El cambio es solo de código y
tests; rollback = revertir el commit.
