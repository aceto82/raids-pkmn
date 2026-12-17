# Proposal

## Why

`RaidService` difunde los eventos SSE **dentro de la transacción activa y antes del
commit**: `create` (`:107`), `confirm` (`:168`), `unconfirm` (`:183`) y `delete` (`:202`)
llaman a `eventStream.broadcast(...)` mientras la transacción sigue abierta (hallazgo B3
del informe de revisión consolidada). Si el commit falla después (constraint, desconexión,
error de serialización al confirmar), los clientes conectados ya recibieron
`raid_created`/`raid_attendance_changed`/`raid_deleted` para datos que nunca se
persistieron — eventos fantasma. En `confirm` el efecto es doble: el payload lleva el
conteo calculado dentro de la transacción (`toResponse`, `:166`), de modo que un fallo
posterior propaga un conteo no confirmado. Además, aun sin rollback, el evento llega a
los clientes antes de que el dato sea visible para otras transacciones.

## What Changes

- **Mecanismo `@TransactionalEventListener(phase = AFTER_COMMIT)`** (opción B de la
  exploración):
  - `RaidService` deja de inyectar `RaidEventStreamRegistry` e inyecta
    `ApplicationEventPublisher`; los cuatro puntos de difusión publican el `RaidEvent`
    existente (record inmutable ya usado como sobre del stream) con
    `publishEvent(...)`. El payload se construye dentro de la transacción (snapshot) pero
    la entrega ocurre solo tras un commit exitoso.
  - Nueva clase listener (p. ej. `RaidEventListener`) con
    `@TransactionalEventListener(phase = AFTER_COMMIT)` que reenvía el evento al
    `RaidEventStreamRegistry.broadcast(...)`. `fallbackExecution` se queda en su default
    (`false`): todos los puntos de publicación son transaccionales; un evento fuera de
    transacción se descarta (documentado en el javadoc del listener).
  - Efecto colateral positivo: `RaidService` deja de conocer el transporte SSE (reduce el
    acoplamiento entre features señalado en el informe, higiene #9).
- **Tests**:
  - `connectedClientReceivesCreateConfirmAndDeleteEvents` pasa a ejecutarse fuera de la
    transacción del test (`@Transactional(propagation = NOT_SUPPORTED)` en el método):
    con entrega post-commit, una transacción de test que se revierte nunca commitea y no
    vería eventos. El test ya se limpia solo (termina eliminando la raid), de modo que no
    deja residuos; cada llamada al servicio commitea en su propia transacción, replicando
    el comportamiento de producción.
  - Nuevo test de regresión del bug: una transacción que llama a `create` y luego lanza
    (rollback forzado) **no** debe entregar ningún evento a los clientes conectados.
- **Spec**: requirement nuevo en `raid-service` — los eventos del stream SSE se difunden
  únicamente tras el commit exitoso de la transacción que los originó, con el escenario
  "Operación revertida no notifica". El requirement SSE existente no cambia: el
  comportamiento visible para los clientes es el mismo (los eventos siguen llegando,
  ahora post-commit).

**Fuera de alcance:** la race condition de `confirm` (B4 — este change le quita la
visibilidad del fallo, el rollback ya no emite evento, pero la idempotencia pendiente es
otro change), heartbeat/timeout SSE (otro hallazgo) y cualquier cambio en el payload de
los eventos.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: requirement nuevo — los eventos SSE se difunden únicamente tras el
  commit exitoso de la transacción que los originó (escenario "Operación revertida no
  notifica"). El requirement SSE existente queda intacto.

## Impact

- **Backend** (`backend/src/main/java/com/raids/pkmn/raid/`):
  - `service/RaidService.java`: sustituye `RaidEventStreamRegistry` por
    `ApplicationEventPublisher`; los cuatro `broadcast(...)` pasan a `publishEvent(...)`.
  - Nueva clase `RaidEventListener` (listener `AFTER_COMMIT` → `broadcast`).
  - `RaidEventStreamRegistry` sin cambios.
- **Tests** (`RaidControllerTest`): el test de eventos pasa a `NOT_SUPPORTED`; test nuevo
  de rollback sin evento.
- **Verificación**: suite completa `mvn test` en verde; el test SSE existente debe seguir
  pasando con la entrega post-commit (cada operación commitea).
- **Riesgo**: bajo — los listeners `AFTER_COMMIT` son síncronos y corren en el mismo hilo
  tras el commit; el orden de entrega entre eventos se mantiene. El riesgo principal
  (test que asume entrega intra-accional) está acotado e identificado.