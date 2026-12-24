# Proposal

## Why

Los límites de creación (máximo 20 raids activas por usuario y 20 gimnasios
por usuario y día) se verifican con un *check-then-act* — contar y luego
insertar — dentro de una transacción `READ_COMMITTED` sin bloqueos. Dos
peticiones concurrentes del mismo usuario pueden ver ambas el conteo en 19 e
insertar, superando el límite. Las especificaciones ya prometen el rechazo
con 409/429 al alcanzar el máximo, así que el comportamiento concurrente
debe cumplir esa promesa en vez de dejarla como anti-spam best-effort
(hallazgo 4 de `revisiones/2026-12-23-informe-revision-backend.md`).

## What Changes

- La creación de raids y de gimnasios serializa por usuario la verificación
  del límite y la inserción, de modo que peticiones concurrentes del mismo
  usuario no superen el máximo de 20 (raids activas o gimnasios diarios).
- Sin cambios de API, de códigos de error (409 en raids, 429 en gimnasios) ni
  de la semántica del conteo: la ventana de raids activas sigue siendo
  `raidTime + 20 minutos` y la de gimnasios el día calendario
  `America/Bogota`.
- Se añaden tests de concurrencia contra PostgreSQL real que fijan que 20
  creaciones concurrentes producen exactamente 20 éxitos y 1 rechazo.

## Capabilities

### New Capabilities

<!-- Ninguna: se endurece el comportamiento de dos capacidades existentes. -->

### Modified Capabilities

- `raid-service`: el límite de 20 raids activas por usuario SHALL no ser
  superable por creaciones concurrentes del mismo usuario.
- `gym-service`: el límite de 20 gimnasios por usuario y día SHALL no ser
  superable por creaciones concurrentes del mismo usuario.

## Impact

- Código afectado:
  - `backend/src/main/java/com/raids/pkmn/raid/application/RaidWriteService.java`
  - `backend/src/main/java/com/raids/pkmn/raid/application/port/out/RaidRepository.java`
    y su adapter `RaidRepositoryAdapter`.
  - `backend/src/main/java/com/raids/pkmn/gym/application/GymWriteService.java`
  - `backend/src/main/java/com/raids/pkmn/gym/application/port/out/GymRepository.java`
    y su adapter `GymRepositoryAdapter`.
- Tests afectados: tests unitarios de los write services y tests de
  integración con concurrencia (`RaidControllerTest` / `GymControllerTest`
  o clases equivalentes con Testcontainers).
- Sin cambios en frontend, migraciones Flyway, dependencias ni
  configuración. El mecanismo de serialización es específico de PostgreSQL
  (el único motor usado por el proyecto).
