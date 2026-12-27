# Design

## Context

El endpoint admin actual (`GET /api/v1/gyms/admin`) devuelve `List<GymResponse>` sin paginación y solo acepta `status`; su cadena de aplicación es `GymController.listByStatus` → `GymReadService.findAllByStatus` → puerto `GymRepository.findAllByStatus` → `GymJpaRepository.findAllByStatus`. La vista `AdminGymsComponent` consume ese endpoint con un único `httpResource<Gym[]>` y un filtro de estado.

El listado público ya resuelve el mismo problema de forma paginada: `GymController.listGyms` acepta `city`, `search`, `page` y `size`, recorta `size` a `Pagination.MAX_PAGE_SIZE`, rechaza `page` negativo o `size < 1` con 400, y `GymRepositoryAdapter` combina ciudad exacta + búsqueda case-insensitive sobre nombre y dirección con un `Specification` (escapando `%`, `_` y `\`) y ordena por paginación de Spring Data. En el frontend, `GymsComponent` usa `httpResource<GymPageResponse>` con señales, debounce de búsqueda, `deriveCities` y el componente compartido `app-pager`.

Ver `proposal.md` para la motivación y los deltas de spec para el comportamiento exigido.

## Goals / Non-Goals

**Goals:**

- Listado admin paginado en servidor, filtrable por `status`, `city` y `search`, con orden estable por `createdAt` descendente y desempate por `id`.
- Catálogo de ciudades admin (todos los estados) para el selector de la vista.
- Vista admin con búsqueda, ciudad, estado y paginador, reutilizando `app-pager`, `PAGE_SIZE` y `deriveCities`.
- Mantener el flujo de moderación actual (aprobar/inactivar/reactivar/editar) y la seguridad de rol `admin`.

**Non-Goals:**

- No se cambia el listado público ni el endpoint `/cities` (sigue limitado a `ACTIVO`).
- No se añade ordenación por otros campos, exportación, ni persistencia del estado del listado admin entre navegaciones.
- No se introduce un store `@ngrx/signals` para la vista admin: el estado vive en señales locales del componente, como ya hace el resto de la vista.

## Decisions

### D1. El endpoint admin devuelve `GymPageResponse` y acepta `status`, `city`, `search`, `page` y `size`

La respuesta pasa a ser la misma forma que el listado público (`GymResponseAssembler.toPageResponse`), de modo que el frontend reutiliza `GymPageResponse` y `app-pager` sin adaptadores. `status` sigue siendo opcional: ausente, el listado incluye todos los estados. La validación de paginación reutiliza las reglas del listado público (`@Min(0)` en `page`, `@Min(1)` en `size`, recorte a `Pagination.MAX_PAGE_SIZE`, 400 ante valores inválidos). Alternativa descartada: filtrar y paginar en cliente sobre la lista completa, que no escala y contradice el patrón ya establecido de paginación en servidor.

### D2. Un nuevo método de puerto `searchAdmin` con `Specification`, no `findAllByStatus` paginado

`GymReadService` expone `searchAdmin(status, city, search, page, size)` y el puerto añade `Page<Gym> searchAdmin(GymStatus status, String city, String search, int page, int size)`. El adapter construye un `Specification` con predicados opcionales (estado si viene, ciudad exacta si viene, `LIKE` case-insensitive sobre nombre o dirección si viene) y un `PageRequest` con `Sort` por `createdAt` descendente y `id` ascendente. Se reutiliza `likePattern` para escapar comodines. Alternativa descartada: componer llamadas a `findByCityAndStatus`/`findByStatus` y filtrar en memoria, porque pierde la paginación correcta y el `totalElements`.

### D3. Ciudades admin como endpoint propio `GET /api/v1/gyms/admin/cities`

El endpoint público `/cities` filtra por `ACTIVO`; reutilizarlo ocultaría ciudades con solo gimnasios pendientes o inactivos. El nuevo endpoint, con `@PreAuthorize("hasAuthority('ROLE_admin')")`, expone `GymReadService.listAdminCities()` → `GymRepository.findAllCities()` → una query `select distinct g.city from Gym g order by g.city asc` sin filtro de estado. Alternativa descartada: derivar las ciudades del primer bloque paginado, que cambiaría con los filtros y la página.

### D4. Frontend: señales locales + `httpResource` + `app-pager`, sin store

`AdminGymsComponent` mantiene señales `statusFilter`, `cityFilter`, `search` y `page` (0-indexed). La petición se construye en un `computed` que llama a `gymsService.adminGymsRequest(page, PAGE_SIZE, { status, city, search })` y se lee con `httpResource<GymPageResponse>`. El paginador usa `app-pager` con `page` y `totalPages` de la respuesta; cualquier cambio de filtro reinicia `page` a 0, y la búsqueda pasa por un `Subject` con `debounceTime` + `takeUntilDestroyed`, igual que `GymsComponent`. Las ciudades se leen con `httpResource<string[]>` y `deriveCities`. Tras `changeStatus`, `gyms.reload()` recarga conservando los filtros y la página activos. Alternativa descartada: un `signalStore` dedicado, innecesario porque la vista no conserva estado entre navegaciones ni tiene mutaciones optimistas.

### D5. El formulario de edición carga el gimnasio por id (`GET /admin/{id}`), no desde el listado

El formulario de edición (`?edit=<id>`) dependeda de `adminGymsRequest()` sin parámetros y buscaba el gimnasio dentro de la respuesta: funcionaba mientras el endpoint devolviera el catálogo completo, pero con el listado paginado solo trae la primera página y el precargado falla para gimnasios fuera de ella. La vía correcta es el endpoint por id ya contemplado en la aplicación (`GymReadService.getGymForAdmin`, cubierto por `GymReadServiceTest`): `GymController` expone `GET /api/v1/gyms/admin/{id}` con `@PreAuthorize` de admin, y `GymsService.adminGymRequest(id)` lo consume el formulario con su propio `httpResource<Gym>`. Sin colisión de rutas: `/admin/cities` y `/admin/{id}` son rutas literales/parametrizadas distintas y Spring resuelve el literal con prioridad. Alternativa descartada: pedir `size=100` al listado y seguir filtrando en cliente, que vuelve a fallar cuando el catálogo supera el tope.

### D6. El cambio de respuesta es **BREAKING** solo para el consumidor interno

El único consumidor de `GET /api/v1/gyms/admin` es `AdminGymsComponent`/`GymsService.adminGymsRequest`; no hay otros clientes en el repo. La migración es atómica dentro del change (backend y frontend juntos), sin periodo de compatibilidad.

## Risks / Trade-offs

- [Orden por `createdAt` con valores nulos en registros precargados] → El `Sort` de Spring Data coloca los nulos al final en descendente por defecto en PostgreSQL; el desempate por `id` mantiene la paginación determinista incluso si hay empates o nulos.
- [`Specification` con predicados opcionales mal combinados] → Mitigación: tests de integración del adapter/controller cubriendo la combinación de los tres filtros y el caso sin `status`.
- [La vista admin pasa a depender de `totalPages` de la respuesta] → Mitigación: si la respuesta llega con `totalPages` 0, el paginador no se muestra (comportamiento ya cubierto por `PagerComponent`).
- [Búsqueda con debounce que deja la petición anterior en vuelo] → Mitigación: `httpResource` cancela la petición anterior al cambiar la request, y `takeUntilDestroyed` limpia la suscripción al destruir el componente.

## Migration Plan

1. Backend: añadir `searchAdmin`/`findAllCities` al puerto y su adapter, y reescribir `GymController.listByStatus` como listado paginado más el nuevo endpoint de ciudades. Tests de controller y adapter primero.
2. Frontend: actualizar `GymsService` y `AdminGymsComponent` (filtros, paginador, ciudades admin) y sus specs.
3. Verificación: `mvn test` en el backend, `pnpm test` / `pnpm lint` / `pnpm format:check` en el frontend y `openspec validate`.
4. Rollback: revertir el commit del change; no hay migración de datos ni cambios de esquema.
