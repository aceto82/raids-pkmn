# Spec Delta

## ADDED Requirements

### Requirement: Filtrar raids activas por cercanía
El listado de raids activas SHALL aceptar `lat`, `lng` y `radiusKm` como parámetros
opcionales all-or-nothing. Con los tres presentes, SHALL limitar la respuesta a las
raids activas cuyo gimnasio esté a distancia Haversine <= `radiusKm` km del punto,
ordenadas por cercanía y paginadas sobre ese subconjunto, con `distanceKm` (1 decimal)
en cada raid. `radiusKm` SHALL aceptar solo 10, 25, 40 y 55. Con filtro activo, `city`
SHALL ignorarse. Sin ellos, el listado SHALL comportarse como antes.

#### Scenario: Filtrar raids por radio
- **WHEN** un usuario autenticado consulta las raids activas con
  `lat=7.0676&lng=-73.8534&radiusKm=40`
- **THEN** la respuesta contiene únicamente raids activas cuyos gimnasios están a menos
  de 40 km de ese punto, ordenadas de menor a mayor distancia, cada una con su campo
  `distanceKm`, y los metadatos de paginación reflejan solo ese subconjunto

#### Scenario: Radio inválido rechazado
- **WHEN** un usuario autenticado consulta las raids activas con `radiusKm=30`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Coordenadas fuera de rango rechazadas
- **WHEN** un usuario autenticado consulta las raids activas con `lat=95`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición
  no se procesa

#### Scenario: Parámetros de distancia incompletos
- **WHEN** un usuario autenticado consulta las raids activas con `lat` pero sin `lng` ni
  `radiusKm`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo

#### Scenario: Sin raids dentro del radio
- **WHEN** un usuario autenticado consulta con un punto y radio que no contiene raids
  activas
- **THEN** la respuesta es HTTP 200 con una lista vacía y metadatos de paginación con
  cero elementos

#### Scenario: Sin parámetros de distancia
- **WHEN** un usuario autenticado consulta las raids activas sin `lat`, `lng` ni
  `radiusKm`
- **THEN** el comportamiento es el mismo que antes del cambio: raids activas paginadas
  por hora establecida, sin campo `distanceKm`

#### Scenario: Filtrar por cercanía requiere autenticación
- **WHEN** un cliente no autenticado consulta las raids activas con parámetros de
  distancia
- **THEN** la respuesta es HTTP 401 Unauthorized