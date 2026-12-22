# Proposal

## Why

La feature `raid` ya aplica puertos y adapters para los catálogos externos
(`gym`, `level`, `pokemon`), pero el centro de la feature sigue acoplado a la
infraestructura: `RaidService` depende de los repositorios JPA concretos,
devuelve DTOs web, aloja jobs y listeners de SSE, y
`RaidCreateCommand.from(...)` importa el DTO de `raid.web`. Al mismo tiempo,
`AGENTS.md` prescribe una estructura (`entity`/`repository`/`service`/`web`/
`response`) que no impide esas fugas. Con la feature creciendo, conviene
reorganizarla con un patrón hexagonal lite y reemplazar esa prescripción por
la estructura resultante, antes de que el acoplamiento se multiplique.

## What Changes

- Reorganización de la feature `raid` en backend hacia una estructura hexagonal
  lite: `domain/` (agregados JPA con reglas de negocio), `application/`
  (casos de uso y puertos de salida) y `adapter/` (`in/web`,
  `out/persistence`, `out/directory`, `out/streaming`, `out/scheduling`).
- Separación de los casos de uso de aplicación en dos servicios: escritura
  (`create`, `confirm`, `unconfirm`, `delete`, `cleanupExpired`) y lectura
  (`listActive`).
- Puertos de salida propios para la persistencia de raid (en lugar de inyectar
  repositorios JPA concretos en el servicio) y un puerto de publicación de
  eventos (en lugar de `ApplicationEventPublisher` directo).
- El mapeo a tipos de respuesta web (`RaidResponse`, `GymResponse`,
  `LevelResponse`) y la factoría del comando de creación pasan al adapter de
  entrada (`in/web`); el dominio deja de ser anémico y pasa a gobernar reglas
  como la ventana de actividad y la de publicación.
- Actualización de `AGENTS.md`: se reemplaza la prescripción de subpaquetes
  por la estructura hexagonal lite resultante, con sus reglas de dependencia.
  `gym`, `level` y `pokemon` quedan como están por ahora; migran solo si el
  coste es bajo.
- No cambia ningún contrato: rutas, payloads JSON, eventos SSE, códigos de
  estado, reglas de negocio y formato de base de datos se conservan
  exactamente. Es un refactor interno de organización y dependencias.

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: ninguna requirement de comportamiento cambia. -->

## Impact

- **Backend (único alcance):** todos los archivos de
  `backend/src/main/java/com/raids/pkmn/raid/` y sus tests en
  `backend/src/test/java/com/raids/pkmn/raid/` se mueven o se reescriben
  internamente; los tests se reubican para seguir a los paquetes y se dividen
  según los dos servicios de aplicación.
- **Sin cambios en API:** `RaidController` mantiene rutas, métodos, validación
  y códigos de estado; el frontend no se ve afectado.
- **Sin cambios en persistencia:** entidades, migraciones Flyway y consultas
  JPA se conservan; solo cambia el paquete y la forma de acceso.
- **Documentación:** `AGENTS.md` se reescribe en la sección de estructura
  backend; el resto de la documentación del repo no cambia.
- **Riesgo principal:** regresiones de comportamiento por el movimiento de
  clases; se mitiga ejecutando la suite completa de tests de backend y
  manteniendo el contrato observable intacto.
