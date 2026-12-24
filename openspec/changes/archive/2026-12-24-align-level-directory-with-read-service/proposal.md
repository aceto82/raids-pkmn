# Proposal

## Why

`LevelDirectoryAdapter` es el único directorio de salida de `raid` que delega directamente en un repositorio JPA y la entidad de otra feature, mientras `GymDirectoryAdapter` y `PokemonDirectoryAdapter` delegan en el `*ReadService` de su feature. Al consultar sin filtrar por estado, `exists`/`findById`/`findAllByIds` aceptan y exponen niveles inactivos (hoy, Nivel 2 con estado `I`): una raid puede crearse con un nivel que el propio catálogo público (`GET /api/v1/levels`) oculta, rompiendo la consistencia del catálogo y el patrón hexagonal-lite del proyecto.

## What Changes

- Ampliar el puerto de salida `LevelRepository` (feature `level`) con consultas acotadas a niveles activos, implementadas en `LevelJpaRepository` y `LevelRepositoryAdapter` sin mover la constante de estado activo fuera de la capa de persistencia.
- Exponer en `LevelReadService` las capacidades de directorio — `exists`, `findById` y `findAllByIds` — devolviendo solo niveles con estado activo, en línea con `GymReadService` y `PokemonReadService`.
- Re-cablear `LevelDirectoryAdapter` para delegar en `LevelReadService` (nunca en `LevelJpaRepository` ni en la entidad `Level`) y mapear la `LevelView` de `level` a la `LevelView` propia de `raid`; actualizar la documentación del puerto `LevelDirectory` en consecuencia.
- Comportamiento observable: crear una raid con un nivel inactivo se rechaza igual que con un nivel inexistente (HTTP 400, sin persistir), y las lecturas de raids solo resuelven niveles activos (una raid histórica cuyo nivel se desactivó muestra el nivel como ausente).
- Sin cambios de API REST, de esquema de base de datos ni de frontend: `GET /api/v1/levels` ya devolvía solo niveles activos.

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce una capacidad durable nueva. -->

### Modified Capabilities

- `raid-service`: se añade el requisito de que la creación de raid solo acepte niveles activos y de que las lecturas solo resuelvan niveles activos.

## Impact

- Código backend afectado: `level` (`application/LevelReadService`, `application/port/out/LevelRepository`, `adapter/out/persistence/LevelJpaRepository`, `adapter/out/persistence/LevelRepositoryAdapter`) y `raid` (`adapter/out/directory/LevelDirectoryAdapter`, `application/port/out/LevelDirectory`).
- Tests afectados: `LevelReadServiceTest`, `LevelRepositoryAdapterTest`, `LevelDirectoryAdapterTest` (se reorientan de mock de repositorio JPA a mock de `LevelReadService`).
- Sin dependencias nuevas, migraciones Flyway ni cambios en `application.properties`.
