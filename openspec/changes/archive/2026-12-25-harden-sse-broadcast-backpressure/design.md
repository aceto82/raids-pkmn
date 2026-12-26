# Design

## Context

Ver `proposal.md` (Why). Estado actual: `RaidEventStreamRegistry` mantiene una `CopyOnWriteArrayList<SseEmitter>` y `broadcast`/`heartbeat` recorren la lista llamando a `SseEmitter.send(...)` de forma secuencial y bloqueante. `broadcast` se invoca desde `RaidEventListener` con `@TransactionalEventListener(AFTER_COMMIT)` (hilo de la petición, virtual thread) y `heartbeat` desde un `@Scheduled(fixedDelay = 30s)` sobre el `TaskScheduler` por defecto (pool de 1 hilo, sin configuración). `subscribe()` crea `SseEmitter(0L)` sin tope de suscriptores ni cola. El contrato externo (eventos `raid_created` / `raid_attendance_changed` / `raid_deleted`, heartbeat como comentario cada ~30 s, difusión tras commit) está especificado en `raid-service` y no cambia.

## Goals / Non-Goals

**Goals:**

- Que `broadcast` y `heartbeat` nunca bloqueen en red: solo encolan, en tiempo acotado e independiente del estado de los clientes.
- Aislar a cada suscriptor: un cliente lento no retrasa a los demás, a la respuesta de la petición que originó el evento ni a otros `@Scheduled`.
- Backpressure real por suscriptor (cola acotada) y límite global de admisión, ambos configurables.
- Preservar el orden de entrega por suscriptor y el comportamiento de retiro de conexiones muertas.

**Non-Goals:**

- Multi-instancia: el registro sigue en memoria de una sola instancia; la coordinación entre instancias (p. ej. pub/sub externo) queda fuera, como ya está documentado.
- Cambios en el frontend, en los tipos/payloads de evento ni en el intervalo de heartbeat.
- Métricas de Actuator ni un `TaskScheduler` dedicado: el heartbeat deja de bloquear por la cola, por lo que el pool de 1 hilo ya no es un cuello de botella para el cleanup.

## Decisions

### D1. Cola acotada por suscriptor + un escritor (virtual thread) por conexión

Cada suscripción encapsula su `SseEmitter`, una `ArrayBlockingQueue` de capacidad `app.sse.queue-capacity` (default 32) y un virtual thread escritor que es el **único** que llama a `send()` en ese emitter. `broadcast` y `heartbeat` hacen `offer(...)` no bloqueante sobre cada cola y devuelven; el escritor extrae con `take()` y envía en orden FIFO.

- *Alternativa descartada — envío en paralelo con executor por `send`*: desacopla clientes pero no da backpressure (un cliente lento acumula hilos/tareas sin cota) y puede reordenar eventos entre broadcasts concurrentes.
- *Alternativa descartada — `SseEmitter` con timeout*: el timeout no acota el bloqueo de `send()` en un socket lento; solo corta inactividad.
- Virtual threads por suscriptor siguen el precedente de `PokemonDataLoader` (`Thread.ofVirtual()`): son baratos y no consumen hilos de plataforma mientras el escritor espera en el socket. El escritor es la única vía de escritura, lo que evita llamadas concurrentes a `send()` en el mismo emitter.

### D2. Desbordamiento = desconectar al lento

Si `offer(...)` falla porque la cola está llena, la suscripción se evicta: se retira del registro, se cierra su emitter y se detiene su escritor, descartando lo encolado. El cliente `EventSource` reconecta y la app resincroniza la lista (comportamiento ya existente en el frontend).

- *Alternativa descartada — descartar el evento entrante o el más antiguo*: perdería eventos de dominio en silencio y dejaría la lista del cliente desactualizada hasta un refresco no garantizado.
- La evicción es idempotente y compartida con el fallo de `send()` y con `onCompletion`/`onError`: un único camino de cierre, sin importar quién lo dispare primero.

### D3. Heartbeat por la misma cola

El heartbeat encola un mensaje de comentario en la misma cola que los eventos de dominio, en lugar de tener un canal prioritario. Así se preserva el orden relativo y un heartbeat que no cabe en la cola también evicta al suscriptor (equivalente a una conexión muerta). El método `@Scheduled` queda como productor no bloqueante; el escritor sigue siendo el único que toca la red.

### D4. Límite global de suscriptores con admisión atómica

`subscribe()` devuelve `Optional<SseEmitter>`: la comprobación de capacidad y la inserción se hacen de forma atómica (bajo un único cerrojo o con contador atómico) para que dos altas concurrentes no superen el tope. Si no hay hueco, el controller responde **503** y `EventSource` reintentará con su backoff. Tope configurable con `app.sse.max-subscribers` (default 500).

### D5. Propiedades tipadas como las existentes

Nueva `SseProperties` (record) con `@ConfigurationProperties(prefix = "app.sse")`, registrada en `@EnableConfigurationProperties` de la clase principal, igual que `SecurityProperties` y `PokemonProperties`. Validación de mínimo 1 en ambas cifras (p. ej. `@Min(1)`), sin nuevos mecanismos de configuración.

### D6. Tests asíncronos sin nuevas dependencias

La entrega pasa a ser asíncrona, así que los tests actuales que verifican `send()` de forma síncrona tras `broadcast()`/`heartbeat()` deben esperar con polling acotado (deadline) en lugar de añadir Awaitility. El fallo de `send()` y la evicción por cola llena se siguen verificando con emitters espía, forzando la cola llena encolando sin escritor o con capacidad 1. Se conserva la fábrica `createEmitter()` como seam de tests.

## Risks / Trade-offs

- [Un escritor por suscriptor multiplica hilos virtuales] → Son virtuales (daemon, baratos); el límite global de suscriptores acota el total. Sin límite, el riesgo era el mismo que el de conexiones abiertas.
- [Dos broadcasts concurrentes pueden encolar en distinto orden por suscriptor] → Ya ocurría con el bucle síncrono (hilos de petición concurrentes); la spec no garantiza orden global entre commits concurrentes, solo entrega por suscriptor. No se añade un cerrojo global de difusión.
- [Evictar por cola llena puede desconectar a un cliente sano en una ráfaga] → Capacidad 32 es holgada para el ritmo humano de eventos; el cliente reconecta y resincroniza sin perder datos. Ajustable por configuración.
- [El escritor bloqueado en `take()` tras la evicción] → La evicción marca la suscripción como cerrada e interrumpe el virtual thread; `take()` con interrupción termina el bucle sin enviar más.
- [Cambio de firma de `subscribe()`] → Solo lo consume `RaidController`; se traduce a 503. No afecta a `RaidEventListener` ni a la aplicación.

## Migration Plan

Sin migración de datos ni de API más allá del nuevo 503 (que solo aparece al superar el tope, inalcanzable en la escala actual). Despliegue normal: la configuración nueva tiene defaults y el arranque no depende de ella. Rollback: revertir el cambio; el registro vuelve a la difusión síncrona sin afectar persistencia ni eventos ya difundidos.
