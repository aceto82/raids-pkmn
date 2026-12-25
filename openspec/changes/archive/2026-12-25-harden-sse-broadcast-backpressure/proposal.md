# Proposal

## Why

La difusión SSE actual envía de forma síncrona y secuencial a cada suscriptor desde el hilo de la petición (`AFTER_COMMIT`) y desde el scheduler del heartbeat. Un único cliente lento bloquea la entrega a los demás, la respuesta de la operación que originó el evento y el resto de tareas programadas (hallazgo P2.9 del informe de revisión del backend 2026-12-23). El registro además no acota el número de suscriptores ni ofrece backpressure: la memoria y los recursos por conexión crecen sin límite.

## What Changes

- La difusión de eventos y el heartbeat dejan de escribir en red desde el hilo que los origina: cada suscriptor recibe una cola acotada y un escritor dedicado que es el único que escribe en su conexión, de modo que un cliente lento solo se retrasa a sí mismo.
- La cola de cada suscriptor tiene capacidad configurable (default 32 mensajes). Si se llena porque el cliente no consume, el suscriptor se desconecta del registro y su cliente reconecta y resincroniza; no se descartan eventos de dominio en silencio.
- Se impone un límite global configurable de suscriptores (default propuesto: 500). Al alcanzarlo, abrir el stream responde HTTP 503 en lugar de aceptar una conexión más.
- El heartbeat se encola en la misma cola del suscriptor (sin vía prioritaria), preservando el orden de los mensajes y unificando la detección de consumidores lentos o muertos.
- Se mantiene intacto el contrato observable: mismos eventos, mismo intervalo de heartbeat (~30 s) y difusión solo tras el commit; el cambio es de comportamiento interno de entrega y de los límites de admisión.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio endurece el comportamiento de una capacidad existente. -->

### Modified Capabilities

- `raid-service`: difusión SSE no bloqueante con cola acotada por suscriptor, desconexión de consumidores lentos, heartbeat a través de la cola y límite global de suscriptores con HTTP 503.

## Impact

- **Backend**: `RaidEventStreamRegistry` (registro, difusión y heartbeat), `RaidController` (admisión del stream) y una nueva clase de propiedades `app.sse.*` siguiendo el patrón de `SecurityProperties`/`PokemonProperties`; tests de `RaidEventStreamRegistryTest` y de `RaidController`.
- **API**: `GET /api/v1/raids/stream` puede responder 503 cuando se alcanza el límite global de suscriptores; sin otros cambios de contrato (eventos, payloads y autenticación se conservan).
- **Frontend**: sin cambios requeridos; el `EventSource` ya reconecta ante cierres y la app resincroniza tras la reconexión.
- **Sin dependencias nuevas** ni cambios de esquema de base de datos. La solución sigue siendo de instancia única (un registro en memoria por instancia), como ya está documentado.
