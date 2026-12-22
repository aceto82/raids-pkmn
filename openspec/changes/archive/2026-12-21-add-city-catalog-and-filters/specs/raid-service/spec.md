# Spec Delta

## ADDED Requirements

### Requirement: Filtrar raids activas por ciudad
El sistema SHALL aceptar un parámetro opcional `city` en el listado de raids activas
que restringe la respuesta a las raids cuyo gimnasio pertenece a esa ciudad. El filtrado
SHALL aplicarse antes de paginar, de modo que los metadatos de paginación reflejen
únicamente las raids de la ciudad pedida.

#### Scenario: Filtrar raids por ciudad
- **WHEN** un usuario autenticado consulta las raids activas con `city=Barrancabermeja`
- **THEN** la respuesta contiene únicamente raids activas cuyos gimnasios pertenecen a
  "Barrancabermeja", junto con los metadatos de paginación de ese subconjunto

#### Scenario: Filtrar por ciudad combinando paginación
- **WHEN** un usuario autenticado consulta las raids activas con `city=Barrancabermeja`,
  `page=0` y `size=8`
- **THEN** la respuesta contiene como máximo 8 raids activas de esa ciudad ordenadas por
  hora establecida y los metadatos reflejan el total de raids activas de esa ciudad

#### Scenario: Ciudad sin raids activas
- **WHEN** un usuario autenticado consulta las raids activas con una ciudad que no tiene
  gimnasios o que no tiene raids activas
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con
  cero elementos

#### Scenario: Sin parámetro de ciudad
- **WHEN** un usuario autenticado consulta las raids activas sin `city`
- **THEN** el comportamiento es el mismo que antes del cambio: todas las raids activas,
  paginadas

#### Scenario: Filtrar por ciudad requiere autenticación
- **WHEN** un cliente no autenticado consulta las raids activas con `city`
- **THEN** la respuesta es HTTP 401 Unauthorized
