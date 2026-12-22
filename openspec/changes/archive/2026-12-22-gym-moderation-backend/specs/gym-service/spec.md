# Spec Delta

## ADDED Requirements

### Requirement: Creación de gimnasios por usuarios autenticados
El sistema SHALL permitir que un usuario autenticado cree un gimnasio con nombre, dirección, ciudad y coordenadas. El gimnasio creado SHALL nacer con estado `PENDIENTE` y SHALL registrar al usuario que lo creó y la fecha de creación. La respuesta SHALL incluir el gimnasio creado con su estado.

#### Scenario: Crear un gimnasio válido
- **WHEN** un usuario autenticado envía `POST /api/v1/gyms` con nombre, dirección, ciudad y coordenadas válidas
- **THEN** la respuesta es HTTP 201 con el gimnasio creado en estado `PENDIENTE`, con identificador UUID, autor y fecha de creación

#### Scenario: Crear gimnasio sin autenticación
- **WHEN** un cliente no autenticado envía `POST /api/v1/gyms` con datos válidos
- **THEN** la respuesta es HTTP 401 Unauthorized y el gimnasio no se crea

#### Scenario: Crear gimnasio con datos inválidos
- **WHEN** un usuario autenticado envía `POST /api/v1/gyms` con un campo obligatorio ausente o con coordenadas fuera de rango
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y el gimnasio no se crea

### Requirement: Límite de 20 creaciones por usuario y día
El sistema SHALL rechazar la creación de un gimnasio cuando el usuario ya creó 20 gimnasios en el día calendario `America/Bogota` en curso. El conteo SHALL incluir todas las creaciones del día, sin importar el estado final del gimnasio (pendiente, activo o inactivo).

#### Scenario: Límite diario no alcanzado
- **WHEN** un usuario autenticado que creó 19 gimnasios hoy (`America/Bogota`) envía `POST /api/v1/gyms` con datos válidos
- **THEN** la respuesta es HTTP 201 y el gimnasio se crea en estado `PENDIENTE`

#### Scenario: Límite diario alcanzado
- **WHEN** un usuario autenticado que ya creó 20 gimnasios hoy (`America/Bogota`) envía `POST /api/v1/gyms` con datos válidos
- **THEN** la respuesta es HTTP 429 con un mensaje de error descriptivo y el gimnasio no se crea

#### Scenario: Límite es por usuario y reinicia al día siguiente
- **WHEN** un usuario autenticado creó 20 gimnasios el día anterior (`America/Bogota`) y otro usuario creó 20 hoy, y el primero envía `POST /api/v1/gyms` con datos válidos
- **THEN** la respuesta es HTTP 201 y el gimnasio se crea en estado `PENDIENTE`

### Requirement: Visibilidad pública restringida a gimnasios ACTIVO
El sistema SHALL exponer en el catálogo público (listado, detalle, ciudades y cercanía) únicamente los gimnasios con estado `ACTIVO`. Un gimnasio `PENDIENTE` o `INACTIVO` SHALL tratarse como inexistente para cualquier usuario que no sea su creador ni un administrador.

#### Scenario: Listado excluye gimnasios no activos
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms` y existen gimnasios `PENDIENTE` e `INACTIVO` junto a gyms `ACTIVO`
- **THEN** la respuesta es HTTP 200 y contiene únicamente los gimnasios `ACTIVO`

#### Scenario: Detalle de un gimnasio pendiente para otro usuario
- **WHEN** un usuario autenticado que no es el creador realiza `GET /api/v1/gyms/{uuid}` de un gimnasio `PENDIENTE`
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

#### Scenario: Ciudades solo de gimnasios activos
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms/cities` y la única ciudad de un gimnasio `PENDIENTE` no coincide con ninguna ciudad de un gimnasio `ACTIVO`
- **THEN** la respuesta es HTTP 200 y no incluye esa ciudad

#### Scenario: Cercanía excluye gimnasios no activos
- **WHEN** un usuario autenticado consulta por cercanía y dentro del radio hay únicamente gimnasios `PENDIENTE` o `INACTIVO`
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con cero elementos

### Requirement: Consulta de los propios gimnasios
El sistema SHALL permitir que un usuario autenticado consulte los gimnasios que él creó, en cualquier estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`), sin exponer los gimnasios creados por otros usuarios no activos.

#### Scenario: Consultar los propios gimnasios
- **WHEN** un usuario autenticado consulta sus propios gimnasios y creó gimnasios en estados `PENDIENTE`, `ACTIVO` e `INACTIVO`
- **THEN** la respuesta es HTTP 200 con únicamente los gimnasios creados por ese usuario, incluyendo su estado

#### Scenario: Consultar los propios gimnasios sin autenticación
- **WHEN** un cliente no autenticado consulta los gimnasios propios
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Moderación de gimnasios por administradores
El sistema SHALL permitir que un usuario con rol `admin` liste todos los gimnasios filtrando por estado, consulte cualquier gimnasio y cambie su estado entre `PENDIENTE`, `ACTIVO` e `INACTIVO`, y edite sus campos (nombre, dirección, ciudad y coordenadas). Un usuario sin rol `admin` SHALL no poder moderar.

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

### Requirement: Gimnasios precargados como ACTIVO
El sistema SHALL tratar los gimnasios del catálogo precargado como `ACTIVO`, de modo que sigan visibles en el catálogo público tras introducir los estados.

#### Scenario: Catálogo precargado visible tras la moderación
- **WHEN** la aplicación arranca con la base de datos migrada y el catálogo precargado existe
- **THEN** el endpoint `/api/v1/gyms` devuelve los gimnasios precargados con estado `ACTIVO`
