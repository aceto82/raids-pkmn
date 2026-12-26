# Spec Delta

## MODIFIED Requirements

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
