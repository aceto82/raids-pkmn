# Tasks

## 1. Backend: listado propio paginado y filtrable

- [x] 1.1 Añadir al puerto `GymRepository` los métodos `searchMyGyms(createdBy, city, search, page, size)` y `findCitiesByCreatedBy(createdBy)`, y eliminar `findByCreatedBy` (ya sin consumidores) — verificar que compila sin referencias residuales
- [x] 1.2 Implementar en `GymRepositoryAdapter` la `Specification` propia con predicado `createdBy`, ciudad exacta y búsqueda sobre nombre o dirección reutilizando `likePattern`, con `PageRequest` ordenado por `createdAt` DESC y desempate `id` ASC, y la consulta de ciudades propias — verificar con `GymRepositoryAdapterTest` (filtros combinados, aislamiento por `createdBy`, orden estable)
- [x] 1.3 Añadir en `GymJpaRepository` la consulta de ciudades distintas por `createdBy` ordenadas alfabéticamente — verificar con `GymRepositoryAdapterTest`
- [x] 1.4 Exponer `searchMyGyms` y `listMyCities` en `GymReadService` devolviendo `Page<GymView>` y `List<String>` — verificar con `GymReadServiceTest`
- [x] 1.5 Cambiar `GET /mine` en `GymController` a `GymPageResponse` con `page`/`size` (`@Min`, tope `Pagination.MAX_PAGE_SIZE`) y filtros `search`/`city`, y añadir `GET /mine/cities` resolviendo el `Principal` — verificar con `GymControllerTest` (paginación, filtros, 400 por paginación inválida, 401 sin autenticación, ciudades propias)

## 2. Frontend: servicio y helper compartido

- [x] 2.1 Añadir en `GymsService` `myGymsRequest(page, size, filters)` usando `buildListParams` y `myCitiesRequest()` apuntando a `/mine/cities`, con el tipo de filtros de Mis gyms — verificar con `gyms.service.spec.ts` (parámetros generados y URL)
- [x] 2.2 Crear el helper de señales de consulta de listados de gimnasios en `features/gyms/` (señal de consulta, debounce de 300 ms del buscador con `DestroyRef`, `applyFilters` con reseteo a página 0 y sincronización de la señal `page`) — verificar con su spec unitario (debounce, reseteo de página y preservación de filtros al paginar)
- [x] 2.3 Migrar `AdminGymsComponent` al helper sin cambio de comportamiento — verificar que `admin-gyms.component.spec.ts` sigue en verde sin modificaciones de expectativas

## 3. Frontend: vista Mis gyms con filtros y paginación

- [x] 3.1 Reescribir `MyGymsComponent` con buscador (debounce), selector de ciudad (`deriveCities` sobre `myCitiesRequest`), `httpResource<GymPageResponse>` y `PagerComponent` con `PAGE_SIZE`, mostrando el estado de cada gym y mensajes vacíos sensibles a los filtros — verificar con `my-gyms.component.spec.ts` (filtros, paginación, reset de página, estados vacío/error y error de ciudades)
- [x] 3.2 Actualizar la plantilla y estilos de Mis gyms (controles de filtro y paginador, reutilizando las clases de admin) — verificar visualmente que los controles se renderizan y el paginador navega

## 4. Verificación integral

- [x] 4.1 Ejecutar la suite backend de gimnasios (`./mvnw test -Dtest='*Gym*Test'`) y verificar que todo pasa
- [x] 4.2 Ejecutar en `frontend/` `pnpm test -- --run` (o el comando equivalente del repo) y verificar que las specs de gyms pasan
- [x] 4.3 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 4.4 Verificar manualmente con la app levantada: buscar por nombre/dirección, filtrar por ciudad, combinar ambos, paginar y confirmar que un segundo usuario no ve gimnasios ajenos

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado contra las specs sincronizadas.
