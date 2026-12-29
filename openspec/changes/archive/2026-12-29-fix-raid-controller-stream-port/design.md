# Design

## Context

`RaidController` (adapter de entrada) inyecta `RaidEventStreamRegistry` (adapter de salida) y su `subscribe()` devuelve `Optional<SseEmitter>`. El registry posee por suscripción un `SseEmitter`, una cola acotada y un escritor en thread virtual que es el único llamante a `send()`; `RaidEventListener` (mismo paquete de salida) difunde los eventos post-commit vía `broadcast(RaidEvent)`. Ver `proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Eliminar la única dependencia `adapter.in → adapter.out` del backend: `RaidController` solo conoce puertos de `application/port/out/`.
- Que `SseEmitter` (y `SseEventBuilder`) no aparezcan fuera de `adapter/in/web`: ni en la capa application ni en `adapter/out/streaming`.
- Preservar intacta la semántica del stream: límite global de suscriptores (503), cola acotada con evicción de consumidores lentos, heartbeat cada 30 s, difusión post-commit y evicción idempotente.

**Non-Goals:**

- Cambiar el protocolo, los nombres de evento ni los payloads del stream SSE.
- Mover la suscripción a `RaidReadService` (un caso de uso de lectura no debe absorber el ciclo de vida de una conexión de transporte).
- Añadir ArchUnit u otras guardas de arquitectura (fuera de alcance; queda como posible seguimiento).

## Decisions

### Puerto con sink/callback en vez de handle opaco

`application/port/out/RaidEventStream`:

```java
public interface RaidEventStream {
    /** Admitido: true. Límite global alcanzado: false, sin crear conexión. */
    boolean subscribe(RaidEventSink sink);
}
```

y `application/port/out/RaidEventSink`:

```java
public interface RaidEventSink {
    void send(String eventName, Object data);
    void sendHeartbeat();
    /** Registra el callback que el registry invoca al cerrar la conexión. */
    void onDisconnect(Runnable handler);
    /** Cierra la conexión del suscriptor (lo usa la evicción del registry). */
    void close();
}
```

`close()` es necesario porque hoy la evicción del registry llama a `emitter.complete()`: con el emitter dueño del adapter de entrada, el registry necesita un medio neutro para cerrar la conexión al retirar un suscriptor. `close()` dispara `onCompletion`/`onError` del emitter, que reinvocan `evict` de forma idempotente.

El controller crea el `SseEmitter` y un sink (en `adapter/in/web`) que traduce `send` a `emitter.send(SseEmitter.event().name(...).data(..., APPLICATION_JSON))`, `sendHeartbeat` a un comentario SSE y `onDisconnect` a `emitter.onCompletion`/`onError`. El registry mantiene cola, escritor virtual y evicción, pero encola mensajes propios (`Event(name, data)` / `Heartbeat`) y el escritor invoca al sink; las excepciones del sink evictan igual que hoy.

Alternativas descartadas:

- **Puerto que devuelve `Optional<SseEmitter>`**: corrige `in → out` pero deja `SseEmitter` en la capa application.
- **Handle opaco `Optional<StreamHandle>`**: sin métodos útiles el controller no puede entregarlo a Spring MVC; necesitaría igualmente un sink o exponer el emitter.
- **Mover `subscribe()` a `RaidReadService`**: no resuelve la traducción a `SseEmitter` y mezcla transporte con lectura transaccional.
- **Sink con `SseEventBuilder`**: fuga el tipo web al puerto; el sink con `(nombre, payload)` neutros deja la construcción del builder en el adapter de entrada y la serialización sigue siendo Jackson en `emitter.send()`.

### El registry sigue siendo el dueño de la backpressure

La cola, el escritor virtual, el heartbeat y la evicción no se mueven: solo cambia el destino de la escritura (sink en vez de emitter). `broadcast(RaidEvent)` y `heartbeat()` encolan mensajes internos sin tocar transporte, por lo que `RaidEventListener` no cambia.

### Tests

`RaidEventStreamRegistryTest` deja de usar `SpyRegistry`/`createEmitter()` y pasa a sinks falsos que registran invocaciones y pueden fallar bajo demanda (equivale al spy de emitter actual). Los tests de integración de `RaidControllerTest` no cambian: ejercen el endpoint real.

## Risks / Trade-offs

- [El sink de entrada pierde el registro `onCompletion`/`onError` y las conexiones muertas no se evictan] → Mitigación: `onDisconnect` es parte del contrato del puerto y su implementación en `adapter/in/web` registra ambos callbacks; un test cubre que la desconexión retira al suscriptor.
- [Cambiar la cola de `SseEventBuilder` a mensajes internos introduce un tipo nuevo en el registry] → Mitigación: el mensaje interno es un `sealed` privado del registry; la construcción del builder se hace en el momento de `send`, lo que además elimina la precaución actual de un builder nuevo por suscriptor.
- [Refactor sin cambio de comportamiento difícil de validar] → Mitigación: la suite existente (`RaidEventStreamRegistryTest`, `RaidControllerTest`, `RaidEventListenerTest`) debe quedar verde sin cambios de aserciones de comportamiento; solo cambia el mecanismo de los fakes.

## Migration Plan

Sin migración de datos ni de despliegue: cambio interno de backend en un solo commit lógico. Rollback: revert del commit; no hay estado persistido afectado.

## Open Questions

Ninguna.
