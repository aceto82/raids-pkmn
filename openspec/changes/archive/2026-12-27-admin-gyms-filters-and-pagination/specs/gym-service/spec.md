# Spec Delta

## MODIFIED Requirements

### Requirement: Moderación de gimnasios por administradores
El sistema SHALL permitir que un usuario con rol `admin` liste todos los gimnasios filtrando por estado, consulte cualquier gimnasio y cambie su estado entre `PENDIENTE`, `ACTIVO` e `INACTIVO`, y edite sus campos (nombre, dirección, ciudad y coordenadas). Un usuario sin rol `admin` SHALL no poder moderar. El listado admin SHALL ser paginado en servidor y SHALL aceptar además los filtros opcionales `city` (coincidencia exacta) y `search` (coincidencia parcial sin distinguir mayúsculas sobre nombre o dirección), combinables con `status` mediante AND. Sin `status`, el listado SHALL incluir gimnasios de todos los estados, ordenados por `createdAt` descendente y desempate por `id`.

#### Scenario: Admin lista gimnasios por estado
- **WHEN** un usuario con rol `admin` lista los gimnasios filtrando por estado `PENDIENTE`
- **THEN** la respuesta es HTTP 200 con únicamente los gimnasios `PENDIENTE`

#### Scenario: Admin aprueba un gimnasio pendiente
- **WHEN** un usuario con rol `admin` cambia el estado de un gimnasio `PENDIENTE` a `ACTIVO`
- **THEN** la respuesta es HTTP 200 con el gimnasio en estado `ACTIVO` y el gimnasio pasa a ser visible en el catálogo público

#### Scenario: Admin inactiva y reactiva un gimnasio
- **WHEN** un usuario con rol `admin` cambia el estado de un gimnasio `ACTIVO` a `INACTIVO` y luego a `ACTIVO`
- **THEN** cada respuesta es HTTP 200 con el estado resultante, y mientras está `INACTIVO` el gimnasio no aparece en el catálogo público

#### Scenario: Admin edita los campos de un gimnasio
- **WHEN** un usuario con rol `admin` edita nombre, dirección, ciudad y coordenadas de un gimnasio existente
- **THEN** la respuesta es HTTP 200 con los campos actualizados y el estado se mantiene

#### Scenario: Usuario sin rol admin intenta moderar
- **WHEN** un usuario autenticado sin rol `admin` intenta cambiar el estado o editar un gimnasio
- **THEN** la respuesta es HTTP 403 Forbidden y el gimnasio no cambia

#### Scenario: Moderación de un gimnasio inexistente
- **WHEN** un usuario con rol `admin` intenta cambiar el estado o editar un gimnasio que no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

#### Scenario: Listado admin paginado
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin` con `page` y `size`
- **THEN** la respuesta es HTTP 200 con una página (`content`, `pageNumber`, `pageSize`, `totalElements`, `totalPages`) y los gimnasios ordenados por `createdAt` descendente y desempate por `id`

#### Scenario: Listado admin con búsqueda y ciudad
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin` con `search`, `city` y `status`
- **THEN** la respuesta contiene únicamente los gimnasios que cumplen los tres criterios a la vez: nombre o dirección contiene el término sin distinguir mayúsculas, la ciudad coincide exactamente y el estado coincide

#### Scenario: Listado admin sin estado incluye todos los estados
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin` sin `status`
- **THEN** la respuesta incluye gimnasios `PENDIENTE`, `ACTIVO` e `INACTIVO`, paginados y ordenados por `createdAt` descendente

#### Scenario: Paginación admin inválida
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin` con `page` negativo o `size` menor que 1
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo

#### Scenario: Ciudades del listado admin
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin/cities`
- **THEN** la respuesta es HTTP 200 con las ciudades distintas de todos los gimnasios, sin importar su estado, ordenadas alfabéticamente

#### Scenario: Admin consulta un gimnasio por su id
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin/{id}` de un gimnasio en cualquier estado
- **THEN** la respuesta es HTTP 200 con ese gimnasio, incluya o no su estado `ACTIVO`

#### Scenario: Consulta por id de un gimnasio inexistente o sin rol admin
- **WHEN** un usuario con rol `admin` consulta `GET /api/v1/gyms/admin/{id}` de un gimnasio que no existe, o un usuario sin rol `admin` consulta la misma vía
- **THEN** la respuesta es HTTP 404 con un mensaje descriptivo en el primer caso y HTTP 403 en el segundo

#### Scenario: Ciudades admin para usuario sin rol admin
- **WHEN** un usuario autenticado sin rol `admin` consulta `GET /api/v1/gyms/admin/cities`
- **THEN** la respuesta es HTTP 403 Forbidden
