# Spec Delta

## MODIFIED Requirements

### Requirement: Panel de administración de gimnasios
El frontend SHALL ofrecer, solo a usuarios con rol `admin`, un panel para listar todos los gimnasios filtrando por estado, aprobarlos, inactivarlos o reactivarlos, y editar sus campos. El panel SHALL filtrar además por ciudad y por un término de búsqueda sobre nombre o dirección, y SHALL paginar el listado en servidor con 8 registros por página.

#### Scenario: Admin lista gimnasios por estado
- **WHEN** un usuario con rol `admin` abre el panel y filtra por estado `PENDIENTE`
- **THEN** el frontend muestra únicamente los gimnasios `PENDIENTE`

#### Scenario: Admin aprueba un gimnasio
- **WHEN** un usuario con rol `admin` aprueba un gimnasio `PENDIENTE` desde el panel
- **THEN** el gimnasio queda `ACTIVO` y el panel refleja el nuevo estado

#### Scenario: Admin inactiva y reactiva un gimnasio
- **WHEN** un usuario con rol `admin` inactiva un gimnasio `ACTIVO` y luego lo reactiva
- **THEN** el panel refleja cada cambio de estado (`INACTIVO` y de nuevo `ACTIVO`)

#### Scenario: Admin edita los campos de un gimnasio
- **WHEN** un usuario con rol `admin` edita nombre, dirección, ciudad o coordenadas de un gimnasio desde el panel
- **THEN** el frontend guarda los cambios y el gimnasio conserva su estado

#### Scenario: El formulario de edición precarga el gimnasio por id
- **WHEN** un usuario con rol `admin` abre el formulario de edición de un gimnasio (`?edit=<id>`), esté el gimnasio en el estado que esté y aunque no aparezca en la primera página del listado
- **THEN** el frontend consulta el gimnasio por su id vía de administración y precarga nombre, dirección, ciudad y coordenadas en el formulario

#### Scenario: Usuario sin rol admin no accede al panel
- **WHEN** un usuario autenticado sin rol `admin` intenta abrir el panel de administración
- **THEN** el frontend no muestra el panel y lo redirige fuera de la ruta de administración

#### Scenario: Fallo al cargar la lista del panel
- **WHEN** la petición de gimnasios del panel falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios con el filtro aplicado

#### Scenario: Admin busca por nombre o dirección
- **WHEN** un usuario con rol `admin` escribe un término de búsqueda en el panel
- **THEN** el frontend consulta el backend con ese término y muestra únicamente los gimnasios cuyo nombre o dirección lo contienen, sin distinguir mayúsculas

#### Scenario: Admin filtra por ciudad
- **WHEN** un usuario con rol `admin` elige una ciudad en el selector del panel
- **THEN** el frontend consulta el backend con esa ciudad y muestra únicamente los gimnasios de esa ciudad

#### Scenario: Admin combina búsqueda, ciudad y estado
- **WHEN** un usuario con rol `admin` aplica simultáneamente búsqueda, ciudad y estado
- **THEN** el frontend muestra únicamente los gimnasios que cumplen los tres filtros a la vez

#### Scenario: Cambio de filtro reinicia la paginación
- **WHEN** un usuario con rol `admin` cambia la búsqueda, la ciudad o el estado desde una página distinta de la primera
- **THEN** el panel vuelve a la página 0 y muestra los resultados del primer bloque con los filtros aplicados

#### Scenario: Paginador del panel
- **WHEN** el listado admin tiene más de una página
- **THEN** el panel muestra un paginador y permite navegar entre páginas conservando los filtros activos

#### Scenario: Fallo al cargar las ciudades del panel
- **WHEN** la petición de ciudades del panel admin falla
- **THEN** el frontend informa del error en lugar de mostrar un selector de ciudad vacío sin aviso
