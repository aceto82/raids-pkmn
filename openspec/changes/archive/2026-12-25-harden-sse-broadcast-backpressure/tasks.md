# Tasks

## 1. Configuración SSE

- [x] 1.1 Crear `SseProperties` (record, `@ConfigurationProperties(prefix = "app.sse")`) con `queueCapacity` (default 32) y `maxSubscribers` (default 500), ambos con mínimo 1, y registrarla en `@EnableConfigurationProperties` de la clase principal — verificar con `mvn -pl backend test` compilando el contexto sin errores de binding.
- [x] 1.2 Documentar los defaults en `application.yml` como comentarios junto a la configuración existente — verificar que el arranque con `mvn spring-boot:run` (o el perfil de tests) no requiere nuevas variables de entorno.

## 2. Registro con cola por suscriptor

- [x] 2.1 Refactorizar `RaidEventStreamRegistry` a suscripciones con cola acotada (`ArrayBlockingQueue`) y un escritor en virtual thread por suscripción como único llamante a `send()`; `broadcast` y `heartbeat` solo encolan con `offer()` no bloqueante — verificar con `RaidEventStreamRegistryTest` que un suscriptor sano recibe el evento aunque otro no consuma.
- [x] 2.2 Implementar la evicción idempotente (retiro del registro, cierre del emitter e interrupción del escritor) compartida por fallo de `send()`, cola llena y `onCompletion`/`onError`, descartando lo encolado — verificar con tests que la cola llena desconecta al suscriptor y que los demás siguen recibiendo eventos.
- [x] 2.3 Hacer `subscribe()` atómico respecto al límite global y devolver `Optional<SseEmitter>` — verificar con un test que el alta que excede `maxSubscribers` no crea suscripción y que una desconexión libera el hueco.
- [x] 2.4 Adaptar `RaidController.stream()` para responder HTTP 503 cuando `subscribe()` devuelve vacío, conservando autenticación y `TEXT_EVENT_STREAM` — verificar con un test de controller que el 503 se devuelve al alcanzar el límite y 200 con stream por debajo.

## 3. Tests del comportamiento asíncrono

- [x] 3.1 Actualizar `RaidEventStreamRegistryTest` a espera con polling acotado (deadline) para la entrega asíncrona, conservando la fábrica `createEmitter()` y los emitters espía; cubrir orden por suscriptor, heartbeat encolado y evicción por cola llena (capacidad 1) — verificar con `mvn -pl backend -Dtest=RaidEventStreamRegistryTest test` en verde.
- [x] 3.2 Verificar que `RaidEventListener` y el resto de la suite no requieren cambios: la difusión sigue tras commit y sin suscriptores es no-op — verificar con `mvn -pl backend test` completa en verde.

## 4. Verificación final

- [x] 4.1 Revisar que ningún método de difusión llama a `send()` fuera del escritor de la suscripción y que `heartbeat` ya no puede bloquear el scheduler — verificar por inspección del diff y con `mvn -pl backend test` en verde.
- [x] 4.2 Ejecutar `openspec validate harden-sse-broadcast-backpressure --strict` y corregir cualquier aviso — verificar que la validación pasa en modo estricto.
