# Tasks

## 1. Cercanía compartida en LocationStore

- [x] 1.1 Añadir `nearbyBlocked`, `nearbyWarning` y `currentNearby` como computeds en `withComputed` de `LocationStore` (conservando los textos actuales de aviso) y verificar que `location.store.spec.ts` cubre: permiso denegado, geolocalización no disponible, filtro inactivo sin posición y filtro activo con posición
- [x] 1.2 Sustituir en `GymsComponent` los tres computeds/método locales por alias de `this.location` y cambiar `this.currentNearby()` por `this.location.currentNearby()` en la inicialización de `query` y en los handlers; verificar que `gyms.component.spec.ts` pasa sin cambios de expectativas
- [x] 1.3 Sustituir en `RaidsComponent` los tres computeds/método locales por alias de `this.location` y cambiar `this.currentNearby()` por `this.location.currentNearby()` en la factory de `listResource`; verificar que `raids.component.spec.ts` pasa sin cambios de expectativas

## 2. Parámetros de listado y PAGE_SIZE compartidos

- [x] 2.1 Crear `core/http/list-params.ts` con `PAGE_SIZE = 8` y `buildListParams({ page, size, search?, city?, nearby? })` (cercanía excluye ciudad) y verificar con su spec: paginación, búsqueda, exclusividad cercanía/ciudad y valores por defecto
- [x] 2.2 Migrar `RaidsService.listRaidsRequest` y `GymsService.listGymsRequest` al helper (el default de `size` de gyms pasa a `PAGE_SIZE`), sin cambiar firmas ni URLs, y verificar que `raids.service.spec.ts` y `gyms.service.spec.ts` pasan sin cambios de expectativas
- [x] 2.3 Sustituir la constante local de `RaidsComponent` y `GymsComponent.PAGE_SIZE` por el `PAGE_SIZE` compartido y verificar que ambos specs de componentes siguen verdes

## 3. Recurso de ciudades compartido

- [x] 3.1 Crear `core/http/cities-resource.ts` con la factory `citiesResource(request)` que devuelve `{ cities, citiesError }` con el guard de `error()` actual, y verificar con su spec: lista en éxito y lista vacía + `citiesError` en error
- [x] 3.2 Migrar `GymsComponent` y `RaidsComponent` a la factory (pasando su propio `service.listCitiesRequest`), eliminando los `httpResource` y computeds locales de ciudades, y verificar que ambos specs de componentes siguen verdes sin tocar las plantillas

## 4. Verificación de integración

- [x] 4.1 Ejecutar `pnpm lint` y `pnpm format:check` en `frontend/` y verificar que ambos quedan verdes
- [x] 4.2 Ejecutar `pnpm test` en `frontend/` (con `CHROME_BIN` si aplica) y verificar 0 fallos, sin reducir el número de tests respecto a la base de 329

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
