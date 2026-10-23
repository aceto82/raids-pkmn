# gym-service Specification

## Purpose

Permite consultar la lista de gimnasios de Pokémon GO disponibles por ciudad y nivel de raid a través de una API REST, con endpoints protegidos por autenticación.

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

### Requirement: Listar gimnasios con filtrado
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de gimnasios, con filtrado opcional por ciudad y nivel de raid.

#### Scenario: Listar todos los gimnasios
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con un arreglo de objetos que contiene datos de gimnasios

#### Scenario: Filtrar gimnasios por ciudad
- **WHEN** un usuario realiza GET `/api/v1/gyms?city=Madrid`
- **THEN** la respuesta contiene únicamente gimnasios cuya ciudad coincide con "Madrid"

#### Scenario: Filtrar gimnasios por nivel de raid
- **WHEN** un usuario realiza GET `/api/v1/gyms?level=5`
- **THEN** la respuesta contiene únicamente gimnasios con nivel 5

#### Scenario: Combinar filtros de ciudad y nivel
- **WHEN** un usuario realiza GET `/api/v1/gyms?city=Tokyo&level=3`
- **THEN** la respuesta contiene únicamente gimnasios que coinciden ambos filtros

#### Scenario: Respuesta paginada incluye metadata
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=1&size=10`
- **THEN** la respuesta incluye metadatos de paginación (totalElements, totalPages, pageNumber) y el arreglo de gimnasios para la página solicitada

### Requirement: Obtener detalle de un gimnasio
El sistema SHALL exponer un endpoint GET que devuelva los datos completos de un gimnasio por su ID.

#### Scenario: Obtener gimnasio existente
- **WHEN** un usuario realiza GET `/api/v1/gyms/1`
- **THEN** la respuesta es HTTP 200 con los datos completos del gimnasio con ID 1

#### Scenario: Gimnasio no encontrado
- **WHEN** un usuario realiza GET `/api/v1/gyms/999` y no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

### Requirement: Datos de ejemplo precargados
El sistema SHALL proveer al menos 3 gimnasios con datos completos precargados al arrancar la aplicación.

#### Scenario: Gimnos precargados disponibles al inicio
- **WHEN** la aplicación arranca
- **THEN** los datos de gimnasos son accesibles inmediatamente sin configuración externa

#### Scenario: Gimnasios con campos completos
- **WHEN** un usuario consulta un gimnasio precargado
- **THEN** cada gimnasio incluye nombre, dirección, ciudad, nivel de raid, coordenadas (latitud/longitud) y coordenadas GPS opcionales
