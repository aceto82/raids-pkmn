# Spec Delta

## ADDED Requirements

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
