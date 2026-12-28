# Proposal

## Why

La vista de administración de gimnasios solo permite filtrar por estado y carga todos los gimnasios en una única respuesta, sin paginación ni búsqueda por ciudad, nombre o dirección. Con el catálogo creciendo, moderar gimnasios se vuelve lento y poco preciso: el administrador no puede localizar rápidamente un gimnasio concreto ni recorrer la cola de forma controlada.

## What Changes

- **BREAKING**: `GET /api/v1/gyms/admin` pasa de devolver una lista completa a devolver una página (`GymPageResponse`) con parámetros `status`, `city`, `search`, `page` y `size`. Sin `status`, sigue devolviendo gimnasios de todos los estados.
- La búsqueda admin `search` coincide (sin distinguir mayúsculas) con el nombre **o** la dirección y se combina con `city` (coincidencia exacta) y `status` mediante AND.
- El listado admin se ordena por `createdAt` descendente, con desempate por `id`, para que la paginación sea estable.
- Nuevo endpoint `GET /api/v1/gyms/admin/cities`, restringido al rol `admin`, con las ciudades distintas de todos los estados, ordenadas alfabéticamente.
- Nuevo endpoint `GET /api/v1/gyms/admin/{id}`, restringido al rol `admin`, que devuelve un gimnasio en cualquier estado (vía `getGymForAdmin`). El formulario de edición lo usa para precargarse por id en lugar de buscar el gimnasio dentro del listado paginado, que ya no trae el catálogo completo.
- La vista `AdminGymsComponent` gana filtros de búsqueda, ciudad y estado, y un paginador reutilizando `app-pager` con 8 registros por página; cualquier cambio de filtro reinicia a la página 0 y la búsqueda se aplica con debounce.
- `GymsService.adminGymsRequest` y el recurso de ciudades admin se actualizan para el nuevo contrato; `changeStatus` y la edición conservan su comportamiento actual, recargando la página con los filtros activos.

## Capabilities

### New Capabilities

- Ninguna. El cambio extiende comportamientos ya cubiertos por las capacidades existentes.

### Modified Capabilities

- `frontend`: el requisito «Panel de administración de gimnasios» se amplía con filtros por búsqueda (nombre o dirección), ciudad y estado, más paginación en servidor con 8 registros por página.
- `gym-service`: el requisito «Moderación de gimnasios por administradores» se amplía con un listado admin paginado y filtrable por `status`, `city` y `search`, y con el catálogo de ciudades admin.

## Impact

- **Backend**: `GymController` (endpoint `/admin` paginado y nuevo `/admin/cities`), `GymReadService`, puerto `GymRepository` y `GymRepositoryAdapter`/`GymJpaRepository` (búsqueda admin paginada y ciudades de todos los estados). Validación de paginación compartida con el listado público (`page`/`size` inválidos → 400, `size` recortado a 100).
- **Frontend**: `AdminGymsComponent` (filtros, paginador, `httpResource`), `GymsService` (`adminGymsRequest`, `adminCitiesRequest` y `adminGymRequest`), `GymFormComponent` (carga del gimnasio en edición por id) y sus specs. Sin dependencias nuevas: reutiliza `app-pager`, `PAGE_SIZE` y los patrones de `GymsComponent`.
- **Sin cambios**: autenticación, guard de rol `admin`, cambio de estado, edición de gimnasios y el resto de endpoints de gimnasios.
