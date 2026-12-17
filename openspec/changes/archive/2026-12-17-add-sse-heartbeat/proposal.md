# Proposal

## Why

El stream SSE de raids (`RaidEventStreamRegistry`) crea sus emitters con `new SseEmitter(0L)` (sin timeout) y solo detecta conexiones muertas cuando un `broadcast` falla. Como los eventos del dominio son esporádicos (app de comunidad), un cliente que muere en silencio —móvil cambiando de red, NAT que descarta el estado TCP sin enviar FIN/RST— deja su emitter acumulado indefinidamente, reteniendo un socket y un contexto async por conexión. Además, el callback `onTimeout` registrado es código muerto: con timeout 0 nunca se dispara. Un heartbeat periódico fuerza envíos regulares que detectan conexiones muertas y mantiene vivas las conexiones a través de proxies intermedios.

## What Changes

- Añadir un heartbeat programado (~cada 30 s) que envíe un comentario SSE (`:hb`, ignorado por `EventSource`) a todos los suscritos; los emitters que fallen al enviar se retiran del registro.
- Mantener los emitters sin timeout (`0L`): la reconexión la gestiona el cliente (`EventSource` nativo) y el heartbeat cubre la detección de conexiones muertas. Se elimina o corrige el `onTimeout` muerto para que el código refleje el comportamiento real.
- Sin cambios en el frontend: los comentarios SSE son ignorados por `EventSource` según la especificación, y la lógica de reconexión/backoff existente no se toca.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: el requirement de notificación en tiempo real mediante SSE gana un requirement nuevo: el servidor SHALL enviar heartbeats periódicos y SHALL retirar del registro los clientes cuya conexión muera, garantizando que el registro no acumule emitters de conexiones muertas.

## Impact

- **Backend**: `RaidEventStreamRegistry` (heartbeat programado vía `@Scheduled`; `@EnableScheduling` ya existe en `RaidsPkmnApplication`).
- **Tests**: `RaidEventStreamRegistryTest` necesita cubrir el heartbeat y la retirada de emitters caídos; los tests de `RaidControllerTest` que tocan el stream no deberían verse afectados.
- **API/contrato**: sin cambios — el stream sigue exponiendo los mismos eventos; los comentarios SSE no son eventos y no llegan a los oyentes del frontend.
- **Frontend, base de datos, configuración**: sin cambios.
