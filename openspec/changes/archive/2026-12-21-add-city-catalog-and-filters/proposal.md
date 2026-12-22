# Proposal

## Why

El filtro por ciudad existe solo a medias: la API de gimnasios ya acepta `?city=` pero la
pantalla de gimnasios no lo expone, y la pantalla de raids no ofrece ningún filtro por
ciudad. Sin un catálogo de ciudades consultable, un selector desplegable tendría que
inventar sus opciones o derivarlas de una página parcial del catálogo. Se propone exponer
las ciudades desde el backend y reutilizarlas como filtro en ambas pantallas.

## What Changes

- Nuevo endpoint autenticado `GET /api/v1/gyms/cities` que devuelve la lista de ciudades
  distintas presentes en el catálogo de gimnasios, ordenadas alfabéticamente.
- Nuevo parámetro opcional `city` en `GET /api/v1/raids`: filtra las raids activas por la
  ciudad de su gimnasio, de forma combinable con la paginación existente y con metadatos
  de paginación correctos (el filtrado se aplica antes de paginar).
- Pantalla de gimnasios: selector de ciudad alimentado por el nuevo endpoint,
  combinable con la búsqueda de texto existente; cambiar de ciudad reinicia a la página 0.
- Pantalla de raids: selector de ciudad alimentado por el mismo endpoint; cambiar de
  ciudad reinicia a la página 0 y las actualizaciones en tiempo real (SSE) se aplican
  sobre la lista filtrada.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio extiende capacidades existentes. -->

### Modified Capabilities

- `gym-service`: nuevo requisito — catálogo de ciudades distintas del catálogo de gimnasios
  (`GET /api/v1/gyms/cities`).
- `raid-service`: nuevo requisito — filtrado de raids activas por ciudad del gimnasio
  (`GET /api/v1/raids?city=`), con paginación correcta.
- `frontend`: nuevos requisitos — selector de ciudad en la pantalla de gimnasios y en la
  pantalla de raids, alimentado por el endpoint de ciudades.

## Impact

- **Backend**: feature `gym` (controller, `GymReadService`, puerto `GymRepository` y
  adapter JPA con query `DISTINCT`); feature `raid` (controller, `RaidReadService`,
  puerto `GymDirectory` con resolución de ids por ciudad y query paginada nueva en
  `RaidJpaRepository`). Sin migraciones Flyway ni cambios de modelo: `city` ya vive en
  `gym`; la raid sigue referenciando solo `gymId`.
- **Frontend**: `GymsService`/`RaidsService` (descriptores `HttpResourceRequest`),
  `GymsComponent` y `RaidsComponent` (selectores y estado de consulta), stores asociados
  si aplica. Sin cambios de autenticación: `/api/**` ya exige sesión Keycloak.
- **Sin breaking changes**: los parámetros son opcionales y los endpoints nuevos son
  aditivos.
