# Proposal

## Why

La feature `gym` sigue organizada en paquetes planos (`entity`, `service`, `web`, `response`, `repository`), mientras `raid` y `pokemon` ya siguen el patrón hexagonal lite definido en `AGENTS.md`: dominio, aplicación con puertos de salida y adapters. El servicio actual filtra infraestructura (devuelve `Page<Gym>` de Spring Data, construye el `Specification` JPA y conoce el repositorio) y `raid` accede a `gym` saltándose su capa de aplicación. Migrar `gym` elimina esa asimetría y deja una única estructura de referencia en el backend.

## What Changes

- Reorganizar `com.raids.pkmn.gym` en `domain/`, `application/` y `adapter/in/web/` + `adapter/out/persistence/`, sin cambiar el mapeo JPA ni el esquema de la base de datos.
- Sustituir `GymService` por un único `GymReadService` de solo lectura (el catálogo es precargado por Flyway y no tiene escrituras): devuelve vistas de aplicación (`GymView` y `GymPage<GymView>`), sin tipos de Spring Data, JPA ni web.
- Introducir el puerto de salida `application/port/out/GymRepository` y la página propia `GymPage`; el `Specification` y la traducción `Page -> GymPage` pasan al nuevo `adapter/out/persistence/GymRepositoryAdapter`.
- Mover `Gym` a `domain/` (la entidad JPA es el agregado) y `GymNotFoundException` a `domain/exception/`; `GpsCoordinates` pasa a ser un value object de dominio.
- Mover `GymController`, `GymResponse` y `GymPageResponse` a `adapter/in/web/`, agregando `GymResponseAssembler` para mapear vistas de aplicación a DTOs de respuesta.
- Desacoplar `raid` de la persistencia de `gym` (opción A): `GymDirectoryAdapter` delegará en `GymReadService` (con `findById` y `findAllByIds`) en lugar de `GymJpaRepository` y la entidad `Gym`, espejo de `PokemonDirectoryAdapter`.
- Migrar los tests de `gym` a las nuevas ubicaciones/capas y actualizar los imports afectados en `raid` y en `GlobalExceptionHandler`.
- Sin cambios de API REST, JSON, paginación, autenticación, Flyway ni frontend; sin cambios en la feature `level` (migración pendiente, fuera de alcance).

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: el refactor no cambia requisitos observables; la spec `gym-service` sigue vigente tal cual. Por eso el cambio declara `skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- **Backend afectado**: `gym` (reorganización completa), `raid/adapter/out/directory/GymDirectoryAdapter` (delegación), `shared/web/GlobalExceptionHandler` (import de la excepción) y tests de `gym`/`raid` que importan los paquetes actuales.
- **API**: sin cambios — endpoints, códigos de estado, mensajes y metadatos de paginación quedan idénticos.
- **Persistencia**: sin cambios de esquema ni de migraciones Flyway.
- **Frontend**: sin cambios.
- **Verificación**: tests unitarios de aplicación y de adapter de persistencia, tests de integración de `GymController` y de `GymDirectoryAdapter`.
