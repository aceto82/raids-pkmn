# Tasks

## 1. Logging del módulo raid

- [x] 1.1 Añadir logger SLF4J a `RaidCleanupJob` y aprovechar el `int` que ya devuelve `RaidService.cleanupExpired()`: loguear a INFO el número de raids expiradas eliminadas, únicamente cuando el conteo sea mayor que 0 (con conteo 0 no loguear, para no generar ruido horario). Seguir el estilo ya existente en `PokemonDataLoader` (SLF4J con parámetros, logger `private static final`). Verificación: `mvn -q compile` en `backend/` compila y los tests de limpieza existentes siguen en verde (`mvn -q test -Dtest=RaidServiceTest`).
- [x] 1.2 Añadir logger SLF4J a `RaidEventStreamRegistry` y loguear a DEBUG la retirada de un emitter con conexión muerta del registro de suscritos en los dos puntos que ya la hacen (`heartbeat()` y `broadcast()`), incluyendo la excepción en el mensaje. No cambiar el comportamiento: solo hacer visible lo que ya ocurre. Verificación: `mvn -q compile` en `backend/` compila y `RaidEventStreamRegistryTest` sigue en verde (`mvn -q test -Dtest=RaidEventStreamRegistryTest`).

## 2. Verificación de integración

- [x] 2.1 La suite completa del backend queda en verde sin modificaciones: `mvn -B test` en `backend/` (el change no altera ningún comportamiento observable por HTTP, todos los tests existentes deben pasar tal cual).