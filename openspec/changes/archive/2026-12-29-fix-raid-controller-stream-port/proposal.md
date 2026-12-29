# Proposal

## Why

`RaidController` (adapter de entrada) inyecta directamente `RaidEventStreamRegistry`, un adapter de salida (`adapter/out/streaming`), y su `subscribe()` devuelve `Optional<SseEmitter>`. Es la única dependencia `adapter.in → adapter.out` del backend y fuga el tipo web `SseEmitter` al adapter de salida, rompiendo la dirección `adapter.in → application → port.out ← adapter.out` que el resto de features (`raid`, `gym`, `pokemon`, `level`) cumple.

## What Changes

- Nuevo puerto de salida `RaidEventStream` en `application/port/out/` con `subscribe(EventSink)`: el adapter de entrada crea el `SseEmitter` y un sink que traduce eventos a `SseEmitter`, y el puerto devuelve si la suscripción fue admitida (para responder 503 al alcanzar el límite global).
- `RaidEventStreamRegistry` implementa el puerto: conserva intacta su semántica actual (cola acotada por suscripción, escritor en thread virtual, heartbeat, evicción idempotente y límite global de suscriptores), pero escribe a través del sink en lugar de llamar a `SseEmitter.send()` directamente.
- `RaidController` deja de conocer `RaidEventStreamRegistry` y `SseEmitter` ya no aparece fuera de `adapter/in/web` (y del registry, que deja de referenciarlo).
- Sin cambios de comportamiento, API, rutas ni requisitos: el stream SSE sigue siendo el mismo (eventos post-commit, heartbeat cada 30 s, evicción de clientes lentos/muertos, 503 al límite). No hay delta de specs (`skip_specs: true`).

## Capabilities

### New Capabilities

<!-- Ninguna: refactor interno, sin cambio de comportamiento. -->

### Modified Capabilities

<!-- Ninguna: los requisitos de `raid-service` (stream SSE, heartbeat, evicción, límite de suscriptores) no cambian. -->

## Impact

- Código afectado: `raid/adapter/in/web/RaidController.java`, `raid/adapter/out/streaming/RaidEventStreamRegistry.java` y su test; nuevo puerto en `raid/application/port/out/`.
- API: sin cambios (mismo endpoint `GET /api/v1/raids/stream`, mismos códigos 200/401/503).
- Dependencias: ninguna nueva.
