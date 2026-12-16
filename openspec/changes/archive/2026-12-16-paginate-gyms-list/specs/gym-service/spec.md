# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Listar gimnasios con filtrado por ciudad`
- TO: `### Requirement: Listar gimnasios con filtrado por ciudad y búsqueda de texto`

## MODIFIED Requirements

### Requirement: Listar gimnasios con filtrado por ciudad y búsqueda de texto
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de gimnasios, con filtrado opcional por ciudad y búsqueda opcional de texto sobre nombre y dirección (sin distinguir mayúsculas). Ambos parámetros SHALL ser combinables.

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