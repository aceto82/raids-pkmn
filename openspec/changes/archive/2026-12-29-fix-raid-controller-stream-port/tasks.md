# Tasks

## 1. Puerto de salida del stream

- [x] 1.1 Crear `application/port/out/RaidEventStream` con `boolean subscribe(RaidEventSink sink)` y `application/port/out/RaidEventSink` con `send(String, Object)`, `sendHeartbeat()`, `onDisconnect(Runnable)` y `close()`; verificar que ningún tipo de `application/` importa `SseEmitter` ni `adapter.out` (grep en `backend/src/main/java/com/raids/pkmn/raid/application`).

## 2. Registry sobre el puerto

- [x] 2.1 Hacer que `RaidEventStreamRegistry` implemente `RaidEventStream`: `subscribe(RaidEventSink)` con admisión atómica y retorno `false` al alcanzar el límite global, sin crear `SseEmitter` ni exponerlo.
- [x] 2.2 Reescribir `Subscription` para encolar mensajes internos (`Event(name, data)` / `Heartbeat`) y que el escritor virtual invoque al sink; excepciones del sink y cola llena evictan igual que antes, y `sink.onDisconnect(evict)` sustituye a `emitter.onCompletion`/`onError`. Verificar con `RaidEventStreamRegistryTest` adaptado a sinks falsos (diffusión, heartbeat, evicción por fallo, cola llena y límite global).
- [x] 2.3 Eliminar `createEmitter()` y los imports de `SseEmitter`/`MediaType` del registry; verificar que `broadcast` y `heartbeat` solo encolan mensajes internos.

## 3. Adapter de entrada

- [x] 3.1 Crear el sink de entrada en `adapter/in/web` que envuelve un `SseEmitter(0L)`: `send` → `SseEmitter.event().name(...).data(..., APPLICATION_JSON)`, `sendHeartbeat` → comentario SSE, `onDisconnect` → `onCompletion`/`onError`.
- [x] 3.2 Cambiar `RaidController` para inyectar `RaidEventStream` (no `RaidEventStreamRegistry`): `stream()` crea emitter + sink, responde 200 con el emitter si `subscribe` devuelve `true` y 503 en caso contrario. Verificar con `RaidControllerTest` (stream autenticado, no autenticado y entrega de eventos) y `grep` de `adapter.out` en `adapter/in/web` sin resultados.

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa del backend (`./mvnw test` en `backend/`) y confirmar verde, incluyendo `RaidEventListenerTest` y los tests SSE de `RaidControllerTest`.
- [x] 4.2 Revisar que no quede ninguna referencia a `RaidEventStreamRegistry` fuera de `adapter/out/streaming` y que `SseEmitter` solo aparezca en `adapter/in/web`.
