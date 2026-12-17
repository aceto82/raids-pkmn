# Design

## Context

Cuatro métodos `@Transactional` de `RaidService` difunden eventos SSE antes del commit
(`create:107`, `confirm:168`, `unconfirm:183`, `delete:202`, todos vía
`RaidEventStreamRegistry.broadcast`). Si el commit falla, los clientes ya recibieron
eventos de datos que nunca se persistieron (eventos fantasma, hallazgo B3 del informe de
revisión consolidada). En `confirm`, el payload lleva el conteo de confirmados calculado
dentro de la transacción (`toResponse:166`), por lo que un fallo posterior propaga un
conteo no confirmado.

Restricciones y hechos verificados en la exploración:

- `RaidEventStreamRegistry` mantiene los `SseEmitter` en memoria y su `broadcast` es
  síncrono e in-process (instancia única del backend); el transporte en sí no cambia.
- `RaidEvent` es ya un record inmutable con `type` + `data` (sobre del stream SSE);
  puede reutilizarse como objeto de evento de aplicación sin clases nuevas.
- El test `connectedClientReceivesCreateConfirmAndDeleteEvents` de `RaidControllerTest`
  llama directamente a `raidService.create/confirm/unconfirm/delete` dentro de la
  transacción del test (clase `@Transactional`). Con entrega post-commit, esa transacción
  de test nunca commitea (se revierte al final) y el test no vería ningún evento: hay que
  sacarlo de la transacción del test. El test termina eliminando la raid que creó, así
  que ejecutado sin transacción no deja residuos.
- Todos los puntos de publicación son transaccionales; no hay llamadas a estos métodos
  fuera de transacción en el código actual (`RaidCleanupJob` invoca `cleanupExpired`,
  que no difunde eventos).
- Spring Boot 4 documenta `@TransactionalEventListener` con `phase = AFTER_COMMIT` y
  `fallbackExecution` por defecto `false` (evento fuera de transacción → se descarta).

## Goals / Non-Goals

**Goals:**

- Que ningún evento SSE se entregue si la transacción que lo originó no commitea.
- Que `RaidService` deje de depender del transporte SSE (publica eventos de aplicación).
- Cobertura de regresión: un test que demuestre rollback → cero eventos.

**Non-Goals:**

- La race condition de `confirm` (B4): este change evita que un `confirm` fallido emita
  evento, pero la idempotencia pendiente es otro change.
- Heartbeat/timeout del stream SSE (otro hallazgo del informe).
- Cambios en el payload o los nombres de los eventos (`raid_created`,
  `raid_attendance_changed`, `raid_deleted` siguen igual).
- Entrega asíncrona de eventos (los listeners siguen siendo síncronos post-commit).

## Decisions

1. **Mecanismo: `@TransactionalEventListener(phase = AFTER_COMMIT)`** (opción B).
   `RaidService` inyecta `ApplicationEventPublisher` y publica el `RaidEvent` existente;
   una nueva clase `RaidEventListener` reenvía al `RaidEventStreamRegistry.broadcast`.
   El payload se construye dentro de la transacción (snapshot inmutable) y la entrega
   ocurre solo tras commit exitoso → fantasma imposible. Alternativa considerada:
   `TransactionSynchronizationManager.registerSynchronization(...afterCommit)` con un
   helper `broadcastAfterCommit` en el registry (opción A) — descartada: mantiene el
   acoplamiento servicio→transporte SSE que el informe señala como higiene (#9), exige
   guardia por si no hay transacción activa y repite la misma lógica en cada callsite;
   el listener es el patrón estándar Spring para exactamente este problema.
2. **Reutilizar `RaidEvent` como objeto de evento de aplicación** (sin jerarquía de
   eventos de dominio nueva): ya es un record inmutable con `type`/`data`, inmutable y
   seguro de capturar en el callback post-commit. Alternativa: envolverlo en eventos de
   dominio dedicados (`RaidCreatedEvent`, etc.) — descartada por ceremony sin beneficio
   actual (no hay otros suscriptores previstos).
3. **`fallbackExecution` en su default (`false`)**: un evento publicado fuera de
   transacción se descarta. Todos los callsites actuales son transaccionales; se documenta
   en el javadoc del listener para que un futuro callsite no transaccional no asuma
   entrega.
4. **Test SSE existente a `@Transactional(propagation = NOT_SUPPORTED)`** a nivel de
   método: cada llamada al servicio commitea en su propia transacción (comportamiento de
   producción) y el test ve los eventos entregados post-commit. No se crea clase nueva de
   test: el test ya se limpia solo (elimina la raid al final). Alternativa considerada:
   commit manual con `TestTransaction` — descartada por oscura y frágil.
5. **Test de regresión del bug**: transacción que llama a `raidService.create(...)` y
   lanza una excepción después (rollback forzado vía `TransactionTemplate` o método
   auxiliar transaccional que llame al servicio y luego lance) → verificar que el registro
   SSE no recibió nada (p. ej. con el `subscriberCount` del registry y/o un emitter espiado
   como ya hace la fábrica `createEmitter` separada para tests). Este test falla con el
   código actual (el broadcast intra-accional sí entrega) y pasa con el arreglo: es la
   demostración directa del fix.

## Risks / Trade-offs

- Un listener `AFTER_COMMIT` que lanza puede loguearse pero no revertir el commit (ya
  ocurrió); `broadcast` ya captura las excepciones por emitter, así que el riesgo residual
  es mínimo.
- Ordering: los listeners síncronos post-commit preservan el orden de publicación entre
  eventos; dos operaciones concurrentes podrían intercambia su orden de entrega, igual que
  hoy (hoy la entrega es aún más prematura).
- El test SSE pasa de transacción de test a transacciones reales por llamada: si el test
  deja de limpiarse bien, los residuos afectarían a otros tests de la clase (que ya
  toleran raids residuales por diseño). Mitigación: el test conserva su `delete` final y
  la suite completa se ejecuta en la verificación.
- Si en el futuro se publica un evento fuera de transacción, se descada silenciosamente
  (`fallbackExecution=false`) → documentado en el javadoc del listener.

## Migration Plan

Sin migración de datos ni pasos de despliegue: cambio de comportamiento interno del
backend. Rollback: revert del commit (los eventos vuelven a emitirse intra-accional).