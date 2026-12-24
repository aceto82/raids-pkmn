# Spec Delta

## ADDED Requirements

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
