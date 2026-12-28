# Tasks

## 1. Backend: puerto y aplicación

- [x] 1.1 Añadir al puerto `GymRepository` los métodos `Page<Gym> searchAdmin(GymStatus status, String city, String search, int page, int size)` y `List<String> findAllCities()`, y exponerlos en `GymReadService` como `searchAdmin(...)` y `listAdminCities()`. Verificación: `GymReadServiceTest` pasa con casos de listado admin paginado y de ciudades de todos los estados.
- [x] 1.2 Implementar `searchAdmin` en `GymRepositoryAdapter` con un `Specification` que combine los predicados opcionales (estado, ciudad exacta, `LIKE` case-insensitive sobre nombre o dirección con `likePattern`) y un `PageRequest` ordenado por `createdAt` descendente y `id` ascendente; implementar `findAllCities` con una query sin filtro de estado. Verificación: `GymRepositoryAdapterTest` pasa con la combinación de los tres filtros, sin `status` y con orden estable.

## 2. Backend: API REST admin

- [x] 2.1 Reescribir `GET /api/v1/gyms/admin` en `GymController` para aceptar `status`, `city`, `search`, `page` y `size`, validar la paginación como el listado público (400 ante `page` negativo o `size < 1`, recorte a `Pagination.MAX_PAGE_SIZE`) y devolver `GymPageResponse` vía `GymResponseAssembler.toPageResponse`. Verificación: `GymControllerTest` pasa con paginación, filtros combinados, sin `status` y paginación inválida.
- [x] 2.2 Añadir `GET /api/v1/gyms/admin/cities` con `@PreAuthorize("hasAuthority('ROLE_admin')")` devolviendo las ciudades de todos los estados. Verificación: `GymControllerTest` pasa con 200 para admin y 403 para un usuario sin rol admin.

## 3. Frontend: servicio y vista admin

- [x] 3.1 Actualizar `GymsService` con `adminGymsRequest(page, size, filters)` que construya los parámetros `status`, `city`, `search`, `page` y `size`, y con `adminCitiesRequest()` para `GET /api/v1/gyms/admin/cities`. Verificación: `gyms.service.spec.ts` pasa comprobando los parámetros enviados.
- [x] 3.2 Reescribir `AdminGymsComponent` con señales `statusFilter`, `cityFilter`, `search` y `page`, petición en `computed` + `httpResource<GymPageResponse>`, búsqueda con debounce y `takeUntilDestroyed`, selector de ciudad con `deriveCities`, y `app-pager` con `PAGE_SIZE` (8). Verificación: `admin-gyms.component.spec.ts` pasa con filtros, paginador y reset a la página 0 al cambiar filtros.
- [x] 3.3 Actualizar la plantilla y los estilos de `admin-gyms` con los controles de búsqueda y ciudad, el paginador y el estado vacío sensible a los filtros, conservando aprobar/inactivar/reactivar/editar y el recarga tras `changeStatus` con los filtros activos. Verificación: `admin-gyms.component.spec.ts` pasa y la plantilla ya no consume `Gym[]` sin paginar.

## 4. Verificación

- [x] 4.1 Ejecutar la suite de backend del feature gym (`mvn test -pl backend` o el comando equivalente del repo) y verificar que pasa sin fallos. Verificación: 0 fallos en los tests de `gym`.
- [x] 4.2 Ejecutar `pnpm format:check`, `pnpm lint` y `pnpm test` en `frontend/` y verificar que quedan en verde. Verificación: los tres comandos terminan sin errores.
- [x] 4.3 Ejecutar `openspec validate admin-gyms-filters-and-pagination` y verificar que el change es válido. Verificación: la validación pasa sin errores.

## 5. Fix: precarga del formulario de edición por id

- [x] 5.1 Añadir `GET /api/v1/gyms/admin/{id}` en `GymController` (rol `admin`, `getGymForAdmin`) y `GymsService.adminGymRequest(id)`. Verificación: `GymControllerTest` pasa con 200 para admin en cualquier estado, 403 sin rol y 404 si no existe; `gyms.service.spec.ts` comprueba el descriptor.
- [x] 5.2 `GymFormComponent` carga el gimnasio en edición con `httpResource<Gym>` sobre `adminGymRequest(editId)` en lugar de buscarlo en el listado paginado. Verificación: `gym-form.component.spec.ts` pasa con un test de precarga por id (gimnasio fuera de la primera página del listado).
- [x] 5.3 Reejecutar las puertas de calidad: `./mvnw test -Djacoco.skip=true` en backend y `pnpm format:check`, `pnpm lint`, `pnpm test` en frontend, más `openspec validate admin-gyms-filters-and-pagination`. Verificación: todo en verde.

## Workflow follow-up

- Archivar el change tras completar la implementación y las verificaciones.
