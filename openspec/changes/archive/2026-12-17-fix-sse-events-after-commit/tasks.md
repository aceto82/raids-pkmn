# Tasks

## 1. Entrega post-commit de los eventos

- [x] 1.1 Crear `RaidEventListener` (paquete `com.raids.pkmn.raid.service`) con un método `@TransactionalEventListener(phase = AFTER_COMMIT)` que reciba el `RaidEvent` publicado y lo reenvíe a `RaidEventStreamRegistry.broadcast(...)`; javadoc explicando la garantía post-commit y que los eventos publicados fuera de transacción se descartan (`fallbackExecution` default `false`); verificar compilación
- [x] 1.2 En `RaidService`, sustituir la dependencia `RaidEventStreamRegistry` por `ApplicationEventPublisher` (campo, constructor y javadoc de clase) y cambiar los cuatro `eventStream.broadcast(RaidEvent...)` por `applicationEventPublisher.publishEvent(RaidEvent...)` (`create`, `confirm`, `unconfirm`, `delete`); verificar compilación

## 2. Tests

- [x] 2.1 Pasar `connectedClientReceivesCreateConfirmAndDeleteEvents` a `@Transactional(propagation = NOT_SUPPORTED)` a nivel de método (con nota en el javadoc: la entrega es post-commit y la transacción del test no commitea); verificar que el test pasa en verde con cada operación commiteando en su propia transacción
- [x] 2.2 Añadir el test de regresión del evento fantasma: una transacción que llama a `raidService.create(...)` y luego lanza (rollback forzado) no entrega ningún evento al registro SSE; verificar que el test falla con el código previo al arreglo y pasa con él (demonstración directa del fix)
- [x] 2.3 Adaptar `RaidServiceTest` (clase de tests unitarios no contemplada en la captura original): mockear `ApplicationEventPublisher` en lugar del registry y verificar `publishEvent(...)`/`verifyNoInteractions` — consecuencia directa de la firma nueva de `RaidService` (tarea 1.2); 17/17 en verde

## 3. Verificación

- [x] 3.1 Ejecutar la suite completa `mvn test` en verde (todos los tests existentes más los nuevos, sin regresiones)

## Workflow follow-up

- Archivar el change (`openspec archive fix-sse-events-after-commit`) cuando se cumplan los requisitos de revisión del proyecto; el sync añadirá al spec principal `raid-service` el requirement nuevo de difusión post-commit con su escenario "Operación revertida no notifica".