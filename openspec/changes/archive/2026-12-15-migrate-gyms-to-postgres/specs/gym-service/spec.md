# Spec Delta

## MODIFIED Requirements

### Requirement: Obtener detalle de un gimnasio
El sistema SHALL exponer un endpoint GET que devuelva los datos completos de un gimnasio por su identificador UUID.

#### Scenario: Obtener gimnasio existente
- **WHEN** un usuario realiza GET `/api/v1/gyms/{uuid}` con un UUID de gimnasio existente
- **THEN** la respuesta es HTTP 200 con los datos completos del gimnasio (identificador UUID, nombre, dirección, ciudad y coordenadas)

#### Scenario: Gimnasio no encontrado
- **WHEN** un usuario realiza GET `/api/v1/gyms/{uuid}` y el gimnasio no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

## REMOVED Requirements

### Requirement: Listar gimnasios con filtrado
**Reason**: El gimnasio ya no tiene nivel de raid (raidLevel eliminado del modelo), por lo que los scenarios de filtrado por nivel de raid y de combinación de filtros dejan de aplicar.
**Migration**: El nuevo requisito "Listar gimnasios con filtrado por ciudad" cubre el listado paginado con filtrado opcional por ciudad.

### Requirement: Datos de ejemplo precargados
**Reason**: El catálogo de ejemplo en memoria (JSON con IDs numéricos y nivel de raid) se reemplaza por el catálogo real de gimnasios de Barrancabermeja persistido en PostgreSQL y sembrado mediante Flyway.
**Migration**: El nuevo requisito "Catálogo de gimnasios precargado" cubre la disponibilidad del catálogo real al arrancar la aplicación, sin nivel de raid.

## ADDED Requirements

### Requirement: Listar gimnasios con filtrado por ciudad
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de gimnasios, con filtrado opcional por ciudad.

#### Scenario: Listar todos los gimnasios
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con un arreglo de objetos que contiene datos de gimnasios

#### Scenario: Filtrar gimnasios por ciudad
- **WHEN** un usuario realiza GET `/api/v1/gyms?city=Barrancabermeja`
- **THEN** la respuesta contiene únicamente gimnasios cuya ciudad coincide con "Barrancabermeja"

#### Scenario: Respuesta paginada incluye metadata
- **WHEN** un usuario realiza GET `/api/v1/gyms?page=1&size=10`
- **THEN** la respuesta incluye metadatos de paginación (totalElements, totalPages, pageNumber) y el arreglo de gimnasios para la página solicitada

### Requirement: Catálogo de gimnasios precargado
El sistema SHALL proveer el catálogo real de gimnasios (datos de Barrancabermeja) persistido en PostgreSQL y sembrado mediante una migración Flyway, con identificadores UUID estables. Cada gimnasio incluye nombre, dirección, ciudad y coordenadas (latitud/longitud), y no incluye nivel de raid.

#### Scenario: Gimnasios disponibles al iniciar la aplicación
- **WHEN** la aplicación arranca con la base de datos migrada
- **THEN** el endpoint `/api/v1/gyms` devuelve el catálogo de gimnasios sembrado sin necesidad de configuración externa adicional

#### Scenario: Gimnasios con campos completos
- **WHEN** un usuario consulta un gimnasio del catálogo
- **THEN** cada gimnasio incluye identificador UUID, nombre, dirección, ciudad y coordenadas, y no incluye nivel de raid