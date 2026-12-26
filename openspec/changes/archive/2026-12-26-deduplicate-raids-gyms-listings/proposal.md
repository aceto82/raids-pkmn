# Proposal

## Why

Los listados de gimnasios y raids duplican lógica idéntica: el estado derivado del
filtro «Cerca de mí» (`nearbyBlocked`, `nearbyWarning`, `currentNearby()`), el
recurso de ciudades con su guard de error, la constante `PAGE_SIZE = 8` y la
construcción de `HttpParams` con la exclusividad cercanía/ciudad. Es la mayor
deuda de mantenibilidad detectada en la revisión frontend de 2026-12-26: cualquier
cambio en el filtro de cercanía o en la paginación debe hacerse dos veces y puede
divergir silenciosamente entre pantallas.

## What Changes

- Mover la derivación del filtro de cercanía a `LocationStore` como computeds
  compartidos (`nearbyBlocked`, `nearbyWarning`, `currentNearby`) y aliasarlos
  desde `GymsComponent` y `RaidsComponent`, que dejan de definirlos localmente.
- Centralizar el tamaño de página de los listados en una constante compartida
  (`PAGE_SIZE = 8`) usada por ambos componentes y por el default de
  `GymsService.listGymsRequest`.
- Extraer un helper compartido de construcción de `HttpParams` para listados
  paginados (página, tamaño, búsqueda opcional y cercanía excluyente sobre
  ciudad) y usarlo desde `RaidsService` y `GymsService`.
- Extraer una factory compartida del recurso de ciudades (`cities` /
  `citiesError`) usada por ambos componentes, que hoy consultan el mismo
  endpoint con el mismo guard de error.
- Sin cambios de comportamiento observable: mismas señales públicas en los
  componentes, mismos textos de aviso, mismas peticiones HTTP y mismo tamaño
  de página. No cambia ninguna API ni el backend.

## Capabilities

### New Capabilities

<!-- Ninguna: refactorización interna sin comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: los requisitos de filtro de cercanía, filtro por ciudad y
     paginación ya están especificados en `frontend` y no cambian. -->

## Impact

- `frontend/src/app/core/geolocation/location.store.ts` (+ su spec): nuevos
  computeds derivados del estado de ubicación.
- `frontend/src/app/shared/utils/` (nuevos, con specs): constante de paginación
  y helper de parámetros de listado; factory del recurso de ciudades.
- `frontend/src/app/features/gyms/gyms.component.ts`,
  `frontend/src/app/features/raids/raids.component.ts`: alias de las computeds
  del store y uso de la factory de ciudades; plantillas sin cambios.
- `frontend/src/app/features/gyms/gyms.service.ts`,
  `frontend/src/app/features/raids/raids.service.ts`: uso del helper de
  parámetros; firmas públicas y URLs sin cambios.
- Tests: los specs existentes de componentes y servicios deben seguir verdes
  sin cambios de expectativas; se añaden specs para los helpers extraídos y
  para los nuevos computeds del store.
- Gates: `pnpm lint`, `pnpm format:check` y `pnpm test` en `frontend/`.
