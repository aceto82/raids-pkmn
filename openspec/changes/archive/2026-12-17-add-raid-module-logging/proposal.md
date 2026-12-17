# Proposal

## Why

El módulo raid es el único de la aplicación que opera sin logging: `RaidCleanupJob` descarta el conteo de raids eliminadas que `RaidService.cleanupExpired()` ya devuelve, y `RaidEventStreamRegistry` retira en silencio los emitters de conexiones muertas. La app carece así de cualquier rastro operativo para diagnosticar problemas (sin logs y sin actuator). Este change atiende el punto 8 de los hallazgos importantes del backend del informe de revisión consolidado (2026-12-16).

## What Changes

- `RaidCleanupJob` registra a nivel INFO el número de raids expiradas eliminadas en cada ejecución del job, únicamente cuando el conteo es mayor que 0 (el servicio ya expone el conteo; el job solo lo descarta hoy).
- `RaidEventStreamRegistry` registra a nivel DEBUG la retirada de un emitter con conexión muerta del registro de suscritos, tanto en el heartbeat como en el broadcast. El comportamiento no cambia: solo se hace visible lo que ya ocurre.
- Sin cambios de comportamiento de la API, sin nuevas dependencias y sin cambios de configuración: el nivel INFO por defecto de Spring Boot basta para el job; el DEBUG del registry se activa solo cuando haga falta diagnosticar.
- **Fuera de alcance** (decisión explícita): logs de auditoría de quién crea/elimina raids (hoy no hay consumidor — no existe moderación ni administración, y `createdBy` ya se persiste en la BD) y actuator/métricas (no hay desplegable que los consuma).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna: el change no modifica comportamiento a nivel de spec. El logging es una Concern de observabilidad a nivel de implementación; las specs del proyecto (`raid-service`, `pokemon-service`) no codifican logs como requisitos en ningún punto. El change opta por specs mediante `skip_specs: true`.

## Impact

- `backend/src/main/java/com/raids/pkmn/raid/service/RaidCleanupJob.java`: logger SLF4J y aprovechamiento del `int` devuelto por `cleanupExpired()`.
- `backend/src/main/java/com/raids/pkmn/raid/service/RaidEventStreamRegistry.java`: `log.debug` en los dos `catch (Exception e)` que retiran emitters.
- Sin impacto en API, frontend, base de datos ni tests existentes (no cambia ningún comportamiento observable por HTTP).