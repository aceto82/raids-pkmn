# Proposal

## Why

`RaidService.confirm` implementa un patrón check-then-act: comprueba
`existsByRaidIdAndUsername` y después hace `save`. Dos confirmaciones concurrentes del
mismo usuario (dos dispositivos, doble toque desde dos clientes) pasan ambas el check y
la segunda colisiona contra la PK compuesta `(raid_id, username)` de
`raid_confirmation`, devolviendo **500 en vez del 200 idempotente** que prometen el
javadoc del controller y el spec `raid-service` (hallazgo B4 del informe de revisión
consolidada). La excepción no estalla en el `save` sino en el auto-flush que provoca la
primera query de `toResponse` (la entidad usa `@IdClass` con id asignado, así que `save`
hace `merge` y difiere el INSERT), y como ningún `@RestControllerAdvice` cubre
`DataIntegrityViolationException`, termina en el 500 genérico de Spring. El guard
`pendingToggles` del frontend solo blinda el doble clic en un mismo dispositivo; dos
dispositivos siguen siendo un escenario plausible (móvil + portátil) y el 500 hace que
ese dispositivo haga rollback optimista y muestre "no se pudo actualizar la
confirmación" aunque el usuario sí quedó confirmado. B1, B2 y B3 ya se corrigieron; B4
es el hallazgo crítico de backend pendiente del informe.

## What Changes

- **Insert atómico en lugar de check-then-act**: nuevo método nativo en
  `RaidConfirmationJpaRepository`, `insertIfAbsent` (`INSERT ... ON CONFLICT DO NOTHING`
  sobre la PK `(raid_id, username)`), que devuelve filas insertadas (0 o 1). `confirm`
  deriva `newlyConfirmed` de ese resultado: sin pre-check y sin excepción bajo
  concurrencia. El evento `raid_attendance_changed` se publica solo si `inserted == 1`
  (misma semántica que el `newlyConfirmed` actual; la difusión post-commit de B3 queda
  intacta).
- **Carrera hermana, alcance secundario**: si el creador borra la raid entre
  `requireActiveRaid` y el insert, la violación de FK también produce hoy un 500.
  `confirm` capturará `DataIntegrityViolationException` y la traducirá a
  `RaidNotFoundException` (404), honrando el contrato "404 si la raid no existe o ya no
  está activa".
- **Tests**: actualizar los dos tests de servicio que stubbeaban
  `existsByRaidIdAndUsername`/`save`; test nuevo de servicio para la traducción FK→404;
  test de repositorio sobre PostgreSQL efímero (el slice H2 de `RaidRepositoryTest` no
  soporta `ON CONFLICT`). El test existente `confirmTwiceDoesNotDoubleCount`
  (`RaidControllerTest`, Testcontainers) pasa a ejercitar de punta a punta la ruta de
  0 filas insertadas.
- **Sin cambios** de API, de frontend ni de migraciones: la PK ya existía y la
  unicidad la sigue garantizando la BD; solo cambia el mecanismo con que el servicio la
  honra.

**Fuera de alcance:** la refrescura de `confirmedByMe` en otros dispositivos tras un
evento SSE (el payload solo lleva `raidId` + `confirmedCount`; es un issue menor
independiente), heartbeat/timeout del stream SSE, `unconfirm` (ya es atómico: el DELETE
devuelve filas afectadas) y `create` (PK UUID aleatoria, sin carrera).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: el requirement "Confirmación de asistencia por usuario" añade el
  escenario "Confirmaciones concurrentes del mismo usuario" (ambas peticiones concurrentes
  responden 200 y el conteo incrementa una sola vez). El texto del requirement no cambia;
  el caso de la raid borrada a mitad de vuelo queda cubierto por el escenario existente
  "Confirmar raid inactiva o inexistente" (404).

## Impact

- **Backend** (`backend/src/main/java/com/raids/pkmn/raid/`):
  - `repository/RaidConfirmationJpaRepository.java`: nuevo método `@Modifying` nativo
    `insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt)`.
  - `service/RaidService.java`: `confirm` sustituye `existsByRaidIdAndUsername` + `save`
    por `insertIfAbsent`, con el catch de FK→404. `existsByRaidIdAndUsername` se
    conserva (lo usa `toResponse` para `confirmedByMe` y `listActive`).
- **Tests**: `RaidServiceTest` (dos adaptaciones + uno nuevo), test de repositorio
  nuevo sobre PostgreSQL efímero (Testcontainers ya disponible en el proyecto);
  `RaidControllerTest` sin cambios funcionales.
- **Verificación**: suite completa verde bajo `mvn verify` (los `@SpringBootTest` corren
  contra PostgreSQL efímero en CI).
- **Riesgo**: bajo. La query nativa es específica de PostgreSQL (el proyecto ya es
  PostgreSQL-only: migraciones Flyway, Testcontainers, tipos `TIMESTAMPTZ`). El
  `@Modifying` se ejecuta dentro de la misma transacción y las queries posteriores de
  `toResponse` ven la fila insertada (read-your-writes).
