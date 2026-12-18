# Tasks

## 1. Heartbeat en el registro SSE

- [x] 1.1 Añadir a `RaidEventStreamRegistry` un método de heartbeat `@Scheduled(fixedDelay = 30_000)` que envíe a cada suscriptor `SseEmitter.event().comment("hb")` y retire del registro los emitters que fallen al enviar (misma política que `broadcast`). Verificación: test unitario con el spy `createEmitter()` existente que compruebe que el heartbeat envía a todos los suscritos (`verify(emitter).send(...)`).
- [x] 1.2 Test de retirada de conexiones muertas: heartbeat con un emitter espía que lanza excepción en `send` → ese emitter se retira del registro y los demás siguen recibiendo envíos. Verificación: `RaidEventStreamRegistryTest` con `doThrow` sobre el emitter roto y `subscriberCount()` decrecido.
- [x] 1.3 Test de heartbeat sin suscriptores: no lanza error y no tiene efecto. Verificación: test unitario con registro vacío.
- [x] 1.4 Eliminar el callback `onTimeout` muerto de `subscribe()` (inalcanzable con `SseEmitter(0L)`) y actualizar el javadoc de la clase y del método para reflejar que la limpieza de conexiones muertas la hacen el heartbeat y los fallos de envío. Verificación: revisión del código + suite de tests en verde (ningún test dependía del `onTimeout`).

## 2. Verificación integral

- [x] 2.1 Ejecutar la suite de tests del backend (`mvn test` en `backend/`) y verificar que toda queda en verde, incluidos `RaidEventStreamRegistryTest` y `RaidControllerTest`.
- [x] 2.2 Verificación manual del stream: arrancar el backend y abrir `GET /api/v1/raids/stream` con un cliente autenticado (pedir al usuario el usuario y la contraseña de Keycloak con los que autenticarse; no usar credenciales escritas en el repo) y confirmar con `curl`/DevTools que llegan comentarios `:hb` aproximadamente cada 30 s y que los eventos de dominio (`raid_created`, etc.) siguen entregándose sin alteración.
