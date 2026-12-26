# Proposal

## Why

`RaidWriteService.cleanupExpired()` (invocado cada hora por `RaidCleanupJob`) materializa en memoria todas las raids expiradas y todos sus ids para luego borrar confirmaciones y raids con un único `IN (...)` sin cota. En régimen permanente el job solo recoge ~1 hora de creaciones, pero ante un backlog (caídas del job, despliegues largos, picos de creación) la lista crece sin límite: entidades completas, ids y confirmaciones en heap, y una sentencia con miles de parámetros. El hallazgo 11 del informe de revisión `revisiones/2026-12-23-informe-revision-backend.md` lo señala como fragilidad ante crecimiento de volumen.

## What Changes

- `cleanupExpired()` deja de cargar entidades ni ids: la limpieza pasa a dos borrados por conjunto en la base de datos, filtrados por `raid_time` contra el corte de 24 horas (`RaidSchedule.RETENTION`).
- Se agregan operaciones de borrado por corte temporal a los puertos de salida `RaidRepository` y `RaidConfirmationRepository`, implementadas en los adapters de persistencia con consultas JPQL `@Modifying` (subconsulta sobre `raid_time`). El orden se conserva: primero las confirmaciones de las raids expiradas, luego las raids.
- Se retiran las operaciones que ya no se usan: `RaidRepository.findByRaidTimeBefore` y `RaidConfirmationRepository.deleteByRaidIdIn` (y sus implementaciones JPA/adapter).
- El conteo devuelto por el borrado de raids alimenta el log del job, como hoy.
- Sin cambios en la API REST, en el comportamiento observable de la limpieza (raids con `raid_time` hace más de 24 horas, con sus confirmaciones) ni en la retención de 24 horas.
- Fuera de alcance: las otras cargas sin cota del mismo hallazgo (`listActiveNearby`, `findAllByStatus`/`findByCreatedBy`); se tratarán en changes aparte.

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo para el usuario. -->

### Modified Capabilities

- `raid-service`: se añade el requisito de que la limpieza de retención sea acotada en memoria (borrado por conjunto en la base de datos, sin materializar entidades ni ids expirados), manteniendo intacto el requisito de ciclo de vida existente.

## Impact

- Backend, feature `raid`:
  - `application/RaidWriteService.java` — `cleanupExpired()` simplificado a dos llamadas a puertos.
  - `application/port/out/RaidRepository.java` y `RaidConfirmationRepository.java` — nuevas operaciones por corte; se retiran `findByRaidTimeBefore` y `deleteByRaidIdIn`.
  - `adapter/out/persistence/RaidJpaRepository.java`, `RaidConfirmationJpaRepository.java`, `RaidRepositoryAdapter.java`, `RaidConfirmationRepositoryAdapter.java`.
- Tests: `RaidWriteServiceTest` (mocks de los nuevos puertos), `RaidRepositoryTest` (H2: borrado por conjunto sobre `raid_time`, orden confirmaciones → raids) y `RaidConfirmationJpaRepositoryTest` si aplica.
- Sin migraciones Flyway: se reutiliza el índice `idx_raid_time` (V3).
- Sin cambios de frontend ni de dependencias.
