# gym-service Specification

## Purpose

Permite consultar la lista de gimnasios de Pokémon GO disponibles por ciudad a través de una API REST, con los datos persistidos en PostgreSQL y endpoints protegidos por autenticación.

## Requirements

### Requirement: Secured API endpoints
El sistema SHALL requiere que todos los endpoints del gym-service sean accedidos solo por usuarios autenticados mediante Keycloak.

#### Scenario: Accessing list of gyms requires authentication
- **WHEN** an unauthenticated client performs `GET /api/v1/gyms`
- **THEN** the system SHALL respond with HTTP 401 Unauthorized.

#### Scenario: Accessing list of gyms with authentication
- **WHEN** an authenticated client performs `GET /api/v1/gyms`
- **THEN** the system SHALL respond with HTTP 200 and the list of gyms.

#### Scenario: Accessing gym details requires authentication
- **WHEN** an unauthenticated client performs `GET /api/v1/gyms/1`
- **THEN** the system SHALL respond with HTTP 401 Unauthorized.

#### Scenario: Accessing gym details with authentication
- **WHEN** an authenticated client performs `GET /api/v1/gyms/1`
- **THEN** the system SHALL respond with HTTP 200 and gym details.

### Requirement: Listar gimnasios con filtrado por ciudad y búsqueda de texto
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de gimnasios, con filtrado opcional por ciudad y búsqueda opcional de texto sobre nombre y dirección (sin distinguir mayúsculas), combinables entre sí. El tamaño de página SHALL tener un tope máximo de 100 elementos (un `size` mayor se recorta al tope y la respuesta refleja el tamaño efectivo). Los parámetros de paginación inválidos (`page` negativo o `size` menor que 1) SHALL rechazarse con HTTP 400 y un mensaje de error descriptivo.

#### Scenario: Listar todos los gimnasios
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con un arreglo de objetos que contiene datos de gimnasios

#### Scenario: Filtrar gimnasios por ciudad
- **WHEN** un usuario realiza GET `/api/v1/gyms?city=Barrancabermeja`
- **THEN** la respuesta contiene únicamente gimnasios cuya ciudad coincide con "Barrancabermeja"

#### Scenario: Buscar gimnasios por nombre o dirección
- **WHEN** un usuario realiza GET `/api/v1/gyms?search=centro`
- **THEN** la respuesta contiene únicamente los gimnasios cuyo nombre o dirección contiene "centro", sin distinguir mayúsculas de minúsculas

#### Scenario: Combinar búsqueda y ciudad
- **WHEN** un usuario realiza GET `/api/v1/gyms?city=Barrancabermeja&search=centro`
- **THEN** la respuesta contiene únicamente los gimnasios de la ciudad "Barrancabermeja" cuyo nombre o dirección contiene "centro"

#### Scenario: Respuesta paginada incluye metadata
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=1&size=10`
- **THEN** la respuesta incluye metadatos de paginación (totalElements, totalPages, pageNumber) y el arreglo de gimnasios para la página solicitada

#### Scenario: Tamaño de página por encima del tope
- **WHEN** un usuario realiza GET `/api/v1/gyms?size=1000000`
- **THEN** la respuesta es HTTP 200 con como máximo 100 elementos y los metadatos reflejan el tamaño de página efectivo (100)

#### Scenario: Parámetros de paginación inválidos
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=-1` o GET `/api/v1/gyms?size=-5` o GET `/api/v1/gyms?size=0`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición no se procesa

### Requirement: Obtener detalle de un gimnasio
El sistema SHALL exponer un endpoint GET que devuelva los datos completos de un gimnasio por su identificador UUID.

#### Scenario: Obtener gimnasio existente
- **WHEN** un usuario realiza GET `/api/v1/gyms/{uuid}` con un UUID de gimnasio existente
- **THEN** la respuesta es HTTP 200 con los datos completos del gimnasio (identificador UUID, nombre, dirección, ciudad y coordenadas)

#### Scenario: Gimnasio no encontrado
- **WHEN** un usuario realiza GET `/api/v1/gyms/{uuid}` y el gimnasio no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

### Requirement: Catálogo de gimnasios precargado
El sistema SHALL proveer el catálogo real de gimnasios (datos de Barrancabermeja) persistido en PostgreSQL y sembrado mediante una migración Flyway, con identificadores UUID estables. Cada gimnasio incluye nombre, dirección, ciudad y coordenadas (latitud/longitud), y no incluye nivel de raid.

#### Scenario: Gimnasios disponibles al iniciar la aplicación
- **WHEN** la aplicación arranca con la base de datos migrada
- **THEN** el endpoint `/api/v1/gyms` devuelve el catálogo de gimnasios sembrado sin necesidad de configuración externa adicional

#### Scenario: Gimnasios con campos completos
- **WHEN** un usuario consulta un gimnasio del catálogo
- **THEN** cada gimnasio incluye identificador UUID, nombre, dirección, ciudad y coordenadas, y no incluye nivel de raid

### Requirement: Catálogo de ciudades de gimnasios
El sistema SHALL exponer un endpoint autenticado `GET /api/v1/gyms/cities` que devuelva la
lista de ciudades distintas presentes en el catálogo de gimnasios, ordenadas
alfabéticamente y sin duplicados. La lista SHALL reflejar únicamente las ciudades de los
gimnasios persistidos; no se permiten valores escritos por el cliente. El endpoint SHALL
ser accesible solo por usuarios autenticados, igual que el resto de la API de gimnasios.

#### Scenario: Listar ciudades del catálogo
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms/cities`
- **THEN** la respuesta es HTTP 200 con la lista de ciudades distintas del catálogo,
  ordenadas alfabéticamente, sin duplicados

#### Scenario: Ciudades reflejan el catálogo persistido
- **WHEN** el catálogo contiene gimnasios de una sola ciudad
- **THEN** la respuesta contiene únicamente esa ciudad, una sola vez

#### Scenario: Listar ciudades requiere autenticación
- **WHEN** un cliente no autenticado realiza `GET /api/v1/gyms/cities`
- **THEN** la respuesta es HTTP 401 Unauthorized

#### Scenario: Catálogo vacío
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms/cities` y no hay gimnasios
  persistidos
- **THEN** la respuesta es HTTP 200 con una lista vacía

### Requirement: Filtrar y ordenar gimnasios por cercanía
El listado de gimnasios SHALL aceptar `lat`, `lng` y `radiusKm` como opcionales
all-or-nothing. Con los tres, SHALL limitar la respuesta a los gimnasios a distancia
Haversine <= `radiusKm` km del punto, ordenados por cercanía, paginados sobre ese
subconjunto y con `distanceKm` (1 decimal) en cada uno. `radiusKm` SHALL aceptar solo
10, 25, 40 y 55. El filtro SHALL combinarse con la búsqueda; con filtro activo, `city`
SHALL ignorarse. Sin ellos, el listado SHALL comportarse como antes.

#### Scenario: Filtrar gimnasios por radio
- **WHEN** un usuario autenticado realiza
  `GET /api/v1/gyms?lat=7.0676&lng=-73.8534&radiusKm=40`
- **THEN** la respuesta contiene únicamente gimnasios a menos de 40 km de ese punto,
  ordenados de menor a mayor distancia, cada uno con su campo `distanceKm`, y los
  metadatos de paginación reflejan solo ese subconjunto

#### Scenario: Radio inválido rechazado
- **WHEN** un usuario autenticado realiza
  `GET /api/v1/gyms?lat=7.0676&lng=-73.8534&radiusKm=30`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Coordenadas fuera de rango rechazadas
- **WHEN** un usuario autenticado realiza
  `GET /api/v1/gyms?lat=95&lng=-73.8534&radiusKm=40`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Parámetros de distancia incompletos
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms?lat=7.0676` sin `lng` ni
  `radiusKm`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo

#### Scenario: Sin gimnasios dentro del radio
- **WHEN** un usuario autenticado consulta con un punto y radio que no contiene ningún
  gimnasio del catálogo
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con
  cero elementos

#### Scenario: Combinar distancia con búsqueda de texto
- **WHEN** un usuario autenticado realiza
  `GET /api/v1/gyms?lat=7.0676&lng=-73.8534&radiusKm=25&search=centro`
- **THEN** la respuesta contiene únicamente los gimnasios dentro del radio cuyo nombre
  o dirección contiene "centro", ordenados por distancia

#### Scenario: Sin parámetros de distancia
- **WHEN** un usuario autenticado realiza `GET /api/v1/gyms?page=0&size=20` sin
  `lat`, `lng` ni `radiusKm`
- **THEN** el comportamiento es el mismo que antes del cambio: listado paginado sin
  campo `distanceKm` y con el orden anterior

#### Scenario: Filtrar por cercanía requiere autenticación
- **WHEN** un cliente no autenticado realiza
  `GET /api/v1/gyms?lat=7.0676&lng=-73.8534&radiusKm=40`
- **THEN** la respuesta es HTTP 401 Unauthorized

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
El sistema SHALL permitir que un usuario autenticado consulte los gimnasios que él creó, en cualquier estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`), sin exponer los gimnasios creados por otros usuarios no activos. El listado propio SHALL ser paginado en servidor y SHALL aceptar los filtros opcionales `search` (coincidencia parcial sin distinguir mayúsculas sobre nombre o dirección) y `city` (coincidencia exacta), combinables mediante AND. El listado SHALL ordenarse por `createdAt` descendente y desempate por `id`.

#### Scenario: Consultar los propios gimnasios
- **WHEN** un usuario autenticado consulta sus propios gimnasios y creó gimnasios en estados `PENDIENTE`, `ACTIVO` e `INACTIVO`
- **THEN** la respuesta es HTTP 200 con únicamente los gimnasios creados por ese usuario, incluyendo su estado

#### Scenario: Consultar los propios gimnasios sin autenticación
- **WHEN** un cliente no autenticado consulta los gimnasios propios
- **THEN** la respuesta es HTTP 401 Unauthorized

#### Scenario: Listado propio paginado
- **WHEN** un usuario autenticado consulta sus gimnasios con `page` y `size`
- **THEN** la respuesta es HTTP 200 con una página de gimnasios propios y metadatos de paginación

#### Scenario: Listado propio con búsqueda y ciudad
- **WHEN** un usuario autenticado consulta sus gimnasios con `search` y `city`
- **THEN** la respuesta es HTTP 200 con únicamente sus gimnasios cuyo nombre o dirección coinciden con `search` y cuya ciudad coincide con `city`

#### Scenario: Listado propio no expone gimnasios ajenos
- **WHEN** un usuario autenticado aplica filtros que coincidirían con gimnasios creados por otros usuarios
- **THEN** la respuesta no incluye ningún gimnasio creado por otro usuario

#### Scenario: Paginación propia inválida
- **WHEN** un usuario autenticado consulta sus gimnasios con `page` negativo o `size` menor que 1
- **THEN** la respuesta es HTTP 400 Bad Request

#### Scenario: Ciudades de los propios gimnasios
- **WHEN** un usuario autenticado consulta las ciudades de sus gimnasios
- **THEN** la respuesta es HTTP 200 con las ciudades distintas de los gimnasios que creó, en cualquier estado, ordenadas alfabéticamente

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

### Requirement: Gimnasios precargados como ACTIVO
El sistema SHALL tratar los gimnasios del catálogo precargado como `ACTIVO`, de modo que sigan visibles en el catálogo público tras introducir los estados.

#### Scenario: Catálogo precargado visible tras la moderación
- **WHEN** la aplicación arranca con la base de datos migrada y el catálogo precargado existe
- **THEN** el endpoint `/api/v1/gyms` devuelve los gimnasios precargados con estado `ACTIVO`

### Requirement: Búsqueda de texto trata los caracteres especiales como literales
La búsqueda de texto de gimnasios SHALL tratar los caracteres `%`, `_` y `\`
del término buscado como caracteres literales, no como comodines, tanto en el
listado general como combinada con el filtro por cercanía.

#### Scenario: Búsqueda con porcentaje literal
- **WHEN** un usuario realiza GET `/api/v1/gyms?search=%`
- **THEN** la respuesta contiene únicamente los gimnasios cuyo nombre o dirección contiene el carácter `%`, y no todos los gimnasios

#### Scenario: Búsqueda con guion bajo literal
- **WHEN** un usuario realiza GET `/api/v1/gyms?search=a_b`
- **THEN** la respuesta contiene únicamente los gimnasios cuyo nombre o dirección contiene literalmente `a_b`, excluyendo los que contienen `axb` u otra secuencia de un carácter distinto

#### Scenario: Búsqueda con barra invertida literal
- **WHEN** un usuario realiza GET `/api/v1/gyms?search=a\b`
- **THEN** la respuesta contiene únicamente los gimnasios cuyo nombre o dirección contiene literalmente `a\b`

#### Scenario: Búsqueda literal combinada con cercanía
- **WHEN** un usuario autenticado realiza
  `GET /api/v1/gyms?lat=7.0676&lng=-73.8534&radiusKm=25&search=100%`
- **THEN** la respuesta contiene únicamente los gimnasios dentro del radio cuyo nombre o dirección contiene literalmente `100%`, ordenados por distancia

### Requirement: Límite diario de gimnasios no superable bajo concurrencia
El sistema SHALL garantizar que creaciones concurrentes de gimnasios por el
mismo usuario no superen el máximo de 20 gimnasios en el día calendario
`America/Bogota`: cuando el conteo de creaciones del día ya es 20, toda
creación adicional concurrente SHALL rechazarse con HTTP 429, sin importar
la simultaneidad de las peticiones.

#### Scenario: Creaciones concurrentes no superan el límite diario de gimnasios
- **WHEN** un usuario autenticado que creó 19 gimnasios hoy (`America/Bogota`)
  envía dos peticiones de creación de gimnasio válidas de forma concurrente
- **THEN** exactamente una de las dos peticiones crea el gimnasio (quedando
  el usuario con 20 creaciones en el día) y la otra se rechaza con HTTP 429,
  sin crearse

#### Scenario: Creaciones concurrentes de distintos usuarios no se bloquean entre sí
- **WHEN** dos usuarios distintos envían peticiones de creación de gimnasio
  válidas de forma concurrente, cada uno por debajo de su límite diario
- **THEN** ambas peticiones se aceptan con HTTP 201

### Requirement: Invariantes del gimnasio garantizados en el dominio
El sistema SHALL rechazar la creación de un gimnasio cuyos campos incumplen
los invariantes del dominio, independientemente de la capa por la que entre
la petición.

#### Scenario: Campos obligatorios en blanco o demasiado largos
- **WHEN** se intenta crear un gimnasio con `name` o `address` en blanco o
  de más de 255 caracteres, o con `city` en blanco o de más de 100
  caracteres
- **THEN** la respuesta es HTTP 400 y el gimnasio no se crea

#### Scenario: Coordenadas fuera de rango o no finitas
- **WHEN** se intenta crear un gimnasio con latitud fuera de -90 a 90,
  longitud fuera de -180 a 180, o coordenadas no finitas (`NaN` o infinito)
- **THEN** la respuesta es HTTP 400 y el gimnasio no se crea

#### Scenario: Gimnasio válido sigue creándose
- **WHEN** un usuario autenticado crea un gimnasio con campos y coordenadas
  dentro de los invariantes
- **THEN** la respuesta es HTTP 201 y el gimnasio se crea en estado
  `PENDIENTE`

### Requirement: La moderación no admite datos inválidos
El sistema SHALL rechazar la edición de campos y el cambio de estado de un
gimnasio cuando incumplen los invariantes del dominio, sin alterar el
gimnasio persistido.

#### Scenario: Edición con coordenadas inválidas
- **WHEN** un administrador edita un gimnasio con coordenadas fuera de rango
  o no finitas
- **THEN** la respuesta es HTTP 400 y el gimnasio conserva sus datos previos

#### Scenario: Edición con campos en blanco
- **WHEN** un administrador edita un gimnasio dejando `name`, `address` o
  `city` en blanco
- **THEN** la respuesta es HTTP 400 y el gimnasio conserva sus datos previos

#### Scenario: Cambio de estado ausente
- **WHEN** un administrador intenta cambiar el estado de un gimnasio a un
  valor ausente
- **THEN** la respuesta es HTTP 400 y el estado del gimnasio no cambia
