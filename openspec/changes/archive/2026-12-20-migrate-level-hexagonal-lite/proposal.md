# Proposal

## Why

La feature `level` sigue siendo la única del backend organizada en paquetes planos (`entity`, `service`, `web`, `response`, `repository`), mientras `gym`, `pokemon` y `raid` ya siguen el patrón hexagonal lite definido en `AGENTS.md`. `LevelService` depende directamente de `LevelJpaRepository` (Spring Data) y devuelve la entidad JPA, y `LevelResponse.from(Level)` mapea la entidad en el borde web: no hay puerto de salida ni view de aplicación. Migrar `level` elimina esa asimetría y deja una única estructura de referencia en el backend.

## What Changes

- Reorganizar `com.raids.pkmn.level` en `domain/`, `application/` y `adapter/in/web/` + `adapter/out/persistence/`, sin cambiar el mapeo JPA ni el esquema de la base de datos.
- Sustituir `LevelService` por `LevelReadService` de solo lectura (el catálogo es precargado por Flyway y no tiene escrituras): devuelve `List<LevelView>`, sin tipos de Spring Data, JPA ni web.
- Introducir el puerto de salida `application/port/out/LevelRepository` con un único método `findActiveLevels()`; el filtro por estado activo (`"A"`) y el orden del catálogo pasan al nuevo `adapter/out/persistence/LevelRepositoryAdapter`, que delega en `LevelJpaRepository.findByStatusOrderByOrderAsc`.
- Mover `Level` a `domain/` (la entidad JPA es el agregado) y `LevelJpaRepository` a `adapter/out/persistence/`.
- Mover `LevelController` y `LevelResponse` a `adapter/in/web/`, agregando `LevelResponseAssembler` para mapear `LevelView` a DTOs de respuesta y eliminando `LevelResponse.from(Level)`.
- Actualizar solo el import de `LevelJpaRepository` en `raid/adapter/out/directory/LevelDirectoryAdapter` (sigue delegando en el repositorio JPA de `level`, como permiten los adapters de salida; ver `design.md`).
- Migrar los tests de `level` a las nuevas ubicaciones/capas.
- Sin cambios de API REST, JSON, autenticación, Flyway ni frontend.

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: el refactor no cambia requisitos observables; la spec `niveles-service` sigue vigente tal cual. Por eso el cambio declara `skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- **Backend afectado**: `level` (reorganización completa) y `raid/adapter/out/directory/LevelDirectoryAdapter` (únicamente el import del repositorio JPA de `level`).
- **API**: sin cambios — endpoint `GET /api/v1/levels`, campos JSON, orden del catálogo y autenticación quedan idénticos.
- **Persistencia**: sin cambios de esquema ni de migraciones Flyway.
- **Frontend**: sin cambios.
- **Verificación**: tests unitarios de aplicación y de adapter de persistencia, y test de integración de `LevelController` con Testcontainers.
