# Tasks

## 1. Puertos y adapters de persistencia

- [x] 1.1 Agregar `deleteByRaidTimeBefore(OffsetDateTime) → long` a `RaidConfirmationRepository` y a `RaidConfirmationJpaRepository` (borrado `@Modifying` con subconsulta sobre `raid_time`), y delegarlo en `RaidConfirmationRepositoryAdapter`; verificar que el slice de persistencia compila y que `RaidConfirmationJpaRepositoryTest` sigue en verde
- [x] 1.2 Agregar `deleteByRaidTimeBefore(OffsetDateTime) → long` a `RaidRepository` y a `RaidJpaRepository` (borrado `@Modifying` por `raid_time`), y delegarlo en `RaidRepositoryAdapter`; verificar que `RaidRepositoryTest` compila y sigue en verde
- [x] 1.3 Retirar de los puertos y adapters `findByRaidTimeBefore`, `deleteByRaidIdIn` y `deleteAllById` (ya sin consumidores tras el paso 2) y verificar que `grep -rn` no encuentra referencias en `backend/src`

## 2. Caso de uso de limpieza

- [x] 2.1 Reescribir `RaidWriteService.cleanupExpired()` para calcular el corte (`now - RaidSchedule.RETENTION`), borrar primero las confirmaciones y luego las raids con los nuevos métodos por corte, y devolver el conteo del borrado de raids; verificar que la clase compila
- [x] 2.2 Actualizar `RaidWriteServiceTest`: la limpieza verifica las dos llamadas por corte con el corte esperado (now − 24 h), devuelve el conteo de raids borradas y no invoca ningún método por lista de ids; verificar que la suite de la clase pasa

## 3. Tests de persistencia del borrado por conjunto

- [x] 3.1 En `RaidRepositoryTest` (H2): con raids expiradas y no expiradas y confirmaciones asociadas, verificar que el borrado por corte elimina solo las expiradas y sus confirmaciones y devuelve el conteo correcto; verificar que el test pasa sobre H2
- [x] 3.2 Si el borrado por subconsulta JPQL falla en H2 o PostgreSQL, migrar esa sentencia a SQL nativo (misma semántica, ver design Decisión 4) y verificar que los tests de 3.1 y la suite de persistencia pasan en ambos motores
- [x] 3.3 Verificar que `RaidConfirmationJpaRepositoryTest` (PostgreSQL real) cubre o se amplía para el borrado de confirmaciones por corte, y que la suite completa de persistencia pasa

## 4. Verificación integral

- [x] 4.1 Ejecutar la suite completa del backend (`./mvnw test` en `backend/`) y verificar que pasa sin fallos ni errores
- [x] 4.2 Revisar que `RaidCleanupJob` no requiere cambios (sigue consumiendo el `int` de `cleanupExpired()`) y que el log sigue registrando el conteo; verificar con `git diff` que el cambio quedó limitado a la feature `raid` del backend

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
