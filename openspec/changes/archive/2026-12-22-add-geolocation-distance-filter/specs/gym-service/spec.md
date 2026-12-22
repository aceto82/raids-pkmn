# Spec Delta

## ADDED Requirements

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