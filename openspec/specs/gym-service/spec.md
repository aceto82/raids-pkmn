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
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de gimnasios, con filtrado opcional por ciudad y búsqueda opcional de texto sobre nombre y dirección (sin distinguir mayúsculas). Ambos parámetros SHALL ser combinables. El tamaño de página SHALL tener un tope máximo de 100 elementos: un `size` mayor se recorta al tope y la respuesta refleja el tamaño efectivo. Los parámetros de paginación inválidos (`page` o `size` negativos) SHALL rechazarse con HTTP 400 y un mensaje de error descriptivo.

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
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=-1` o GET `/api/v1/gyms?size=-5`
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
