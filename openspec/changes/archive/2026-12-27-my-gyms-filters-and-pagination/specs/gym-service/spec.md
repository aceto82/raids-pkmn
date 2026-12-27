# Spec Delta

## MODIFIED Requirements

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
