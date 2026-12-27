# Proposal

## Why

La vista «Mis gyms» carga todos los gimnasios creados por el usuario en una única respuesta, sin paginación ni filtros: a medida que el usuario acumula gimnasios (cuota de 20 por día), localizar uno concreto se vuelve lento e impreciso. El listado de administración y el catálogo público ya resolvieron este problema con paginación en servidor y filtros por búsqueda y ciudad; «Mis gyms» quedó como la única vista de gimnasios sin ellos.

## What Changes

- **BREAKING**: `GET /api/v1/gyms/mine` pasa de devolver una lista completa a devolver una página (`GymPageResponse`) con parámetros `page` y `size` y los filtros opcionales combinables mediante AND: `search` (coincidencia parcial sin distinguir mayúsculas sobre nombre o dirección) y `city` (coincidencia exacta). El listado se ordena por `createdAt` descendente, con desempate por `id`, para que la paginación sea estable. La validación de paginación es la misma que en el resto de listados: `page` negativo o `size` menor que 1 responden 400 y un `size` mayor se recorta al tope.
- Nuevo endpoint `GET /api/v1/gyms/mine/cities`, autenticado, con las ciudades distintas de los gimnasios creados por el usuario, en cualquier estado, ordenadas alfabéticamente. Ni el catálogo público (`/cities`, solo `ACTIVO`) ni el de administración (`/admin/cities`, todos los usuarios) sirven para el selector de filtro de esta vista.
- La vista `MyGymsComponent` gana un buscador (con debounce), un selector de ciudad y un paginador reutilizando `app-pager` con 8 registros por página; cualquier cambio de filtro reinicia a la página 0. El estado de cada gimnasio sigue mostrándose en cada tarjeta; no se añade filtro por estado.
- El andamiaje de consulta repetido entre las vistas de listado de gimnasios (señal de consulta, debounce del buscador, reseteo de página y construcción de la petición) se extrae a un helper compartido en `features/gyms/` y se adopta en `AdminGymsComponent` y `MyGymsComponent`. `GymsComponent` queda fuera: su store de restore entre navegaciones y el filtro de cercanía lo hacen estructuralmente distinto. Lo ya compartido (`app-pager`, `deriveCities`, `PAGE_SIZE`, `buildListParams`) se reutiliza sin cambios.

## Capabilities

### New Capabilities

- Ninguna. El cambio extiende comportamientos ya cubiertos por las capacidades existentes.

### Modified Capabilities

- `frontend`: el requisito «Mis gimnasios con estado» se amplía con filtros por búsqueda (nombre o dirección) y por ciudad, más paginación en servidor con 8 registros por página.
- `gym-service`: el requisito «Consulta de los propios gimnasios» se amplía con un listado propio paginado y filtrable por `city` y `search`, y con el catálogo de ciudades de los propios gimnasios.

## Impact

- **Backend**: `GymController` (endpoint `/mine` paginado y nuevo `/mine/cities`), `GymReadService`, puerto `GymRepository` y `GymRepositoryAdapter`/`GymJpaRepository` (búsqueda propia paginada y ciudades propias). Sin cambios de seguridad: el endpoint sigue restringido al usuario autenticado y el filtrado por `createdBy` garantiza que ningún usuario vea gimnasios de otros.
- **Frontend**: `MyGymsComponent` (filtros, paginador, `httpResource`), `GymsService` (`myGymsRequest`, `myCitiesRequest`), nuevo helper compartido de consulta de listados de gimnasios y adopción del mismo en `AdminGymsComponent`, y sus specs. Sin dependencias nuevas: reutiliza `app-pager`, `PAGE_SIZE`, `buildListParams` y `deriveCities`.
- **Sin cambios**: autenticación, cuota de creación, cambio de estado, edición de gimnasios y el resto de endpoints de gimnasios.
