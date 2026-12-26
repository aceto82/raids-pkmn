# Design

## Context

Ver `proposal.md` (Why). Estado actual, verificado en el código:

- `RaidWriteService.cleanupExpired()` (`@Transactional`, cada hora vía `RaidCleanupJob`) llama a `RaidRepository.findByRaidTimeBefore(cutoff)`, materializa `List<Raid>` y luego `List<UUID>`, y borra con `RaidConfirmationRepository.deleteByRaidIdIn(ids)` y `RaidRepository.deleteAllById(ids)`.
- `RaidConfirmation` guarda `raidId` como `UUID` plano sin `@ManyToOne`: el esquema H2 generado por Hibernate no tiene FK, por eso el borrado es en dos pasos (confirmaciones primero). Postgres sí tiene `ON DELETE CASCADE` (V3), pero el diseño no debe depender de ello.
- Existe el índice `idx_raid_time` sobre `raid (raid_time)` (V3), apto para filtrar por corte.
- Los tres métodos involucrados (`findByRaidTimeBefore`, `deleteByRaidIdIn`, `deleteAllById`) solo los consume `cleanupExpired()` (verificado por grep en `backend/src`), así que pueden retirarse sin afectar otros casos de uso.
- `RaidRepositoryTest` corre sobre H2 (`@DataJpaTest`) y `RaidConfirmationJpaRepositoryTest` sobre PostgreSQL real (Testcontainers): la validación de la nueva sintaxis de borrado debe cubrir ambos motores.

## Goals / Non-Goals

**Goals:**

- Limpieza de retención con memoria acotada (O(1) respecto al número de raids expiradas): ningún id ni entidad sale de la base de datos.
- Mantener intacto el comportamiento observable: corte `now - RaidSchedule.RETENTION` (24 h), confirmaciones primero, conteo devuelto para el log del job.
- Respetar la estructura hexagonal lite: la lógica de corte y el orden de borrado viven en `RaidWriteService`; los puertos exponen operaciones por corte temporal; los adapters traducen a JPQL.

**Non-Goals:**

- Cambiar la retención (24 h), la cadencia del job (1 h) ni la inactivación de 20 minutos.
- Las otras cargas sin cota del hallazgo 11 (`listActiveNearby`, `findAllByStatus`/`findByCreatedBy`).
- Migraciones de esquema: no se añade ni se modifica ningún índice.

## Decisions

### 1. Borrado por conjunto en BD con subconsulta, no proyección ni lotes

Dos sentencias `@Modifying` filtradas por `raid_time`:

```java
// RaidConfirmationJpaRepository
@Modifying
@Query("delete from RaidConfirmation c where c.raidId in "
     + "(select r.id from Raid r where r.raidTime < :cutoff)")
long deleteByRaidTimeBefore(@Param("cutoff") OffsetDateTime cutoff);

// RaidJpaRepository
@Modifying
@Query("delete from Raid r where r.raidTime < :cutoff")
long deleteByRaidTimeBefore(@Param("cutoff") OffsetDateTime cutoff);
```

Alternativas descartadas:

- **Proyección `select r.id`**: reduce bytes por fila pero sigue materializando todos los ids y un único `IN (...)` sin cota. No resuelve el hallazgo.
- **Lotes con paginación**: acota la memoria a un lote, pero añade bucles, más queries y una transacción larga (o la complejidad de transacciones por lote). El borrado por conjunto lo hace innecesario.

### 2. Forma de los puertos

- `RaidConfirmationRepository.deleteByRaidTimeBefore(OffsetDateTime cutoff) → long`
- `RaidRepository.deleteByRaidTimeBefore(OffsetDateTime cutoff) → long`

`cleanupExpired()` queda como: calcular el corte, borrar confirmaciones, borrar raids y devolver el conteo del segundo borrado. Se retiran `findByRaidTimeBefore`, `deleteByRaidIdIn` y `deleteAllById` de los puertos y de los adapters (quedan sin consumidores).

### 3. Orden y atomicidad

Confirmaciones primero, raids después, dentro de la misma `@Transactional` de `cleanupExpired()`: si el borrado de raids falla, el de confirmaciones se revierte. No se añade `clearAutomatically`/`flushAutomatically`: el camino de limpieza ya no carga entidades en el contexto de persistencia, así que un borrado por conjunto no puede dejar entidades gestionadas obsoletas.

### 4. JPQL primero, nativo como respaldo

Se prefiere JPQL (coherente con el resto de `RaidJpaRepository`). La compatibilidad de la subconsulta en borrados se verifica con el slice H2 de `RaidRepositoryTest` y contra PostgreSQL real; si un motor la rechazara, la alternativa es la misma sentencia en SQL nativo (`DELETE ... WHERE raid_id IN (SELECT id FROM raid WHERE raid_time < ?)`, precedente: `insertIfAbsent`), sin tocar puertos ni servicio.

## Risks / Trade-offs

- [Subconsulta en borrado JPQL no soportada por Hibernate/H2] → Mitigación: test de persistencia H2 + Testcontainers antes de dar por cerrado el change; respaldo nativo documentado en la Decisión 4.
- [Borrado por conjunto salta validaciones de la entidad] → Aceptable: la limpieza no aplica reglas de negocio sobre la raid (solo el corte temporal, ya calculado en el servicio); el agregado no tiene invariantes que proteger al eliminar.
- [Una sola sentencia grande si el backlog es enorme] → La sentencia es de una sola pasada sobre el índice `idx_raid_time`; el coste es de BD, no de heap de la aplicación. Si el volumen llegara a ser extremo, la siguiente evolución sería particionar por rangos de tiempo, fuera de este change.
- [Se retiran métodos de puerto que otros adapters/tests podrían asumir] → Verificado por grep que no tienen otros consumidores; los tests afectados se reescriben en este change.

## Migration Plan

Sin despliegue de datos: change puramente de código. Rollback = revertir el commit; no hay esquema nuevo que deshacer. La primera ejecución del job tras el despliegue puede encontrar un backlog mayor que lo habitual; el borrado por conjunto lo absorbe sin cargar memoria.
