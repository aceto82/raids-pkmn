# Spec Delta

## ADDED Requirements

### Requirement: Filtro de cercanía con geolocalización en el listado de gimnasios
La pantalla de gimnasios SHALL mostrar un control "Cerca de mí" que al activarse obtenga
la ubicación del navegador y consulte el backend con `lat`, `lng` y el radio elegido
(10/25/40/55 km, inicial 40). Mientras esté activo, SHALL deshabilitar el selector de
ciudad, y cada cambio de filtro o radio SHALL reiniciar la paginación. Si el permiso es
denegado o la geolocalización no está disponible, el control SHALL deshabilitarse con
aviso y el resto del listado SHALL seguir funcionando.

#### Scenario: Activar el filtro de cercanía
- **WHEN** el usuario activa "Cerca de mí" y concede el permiso de ubicación
- **THEN** la app consulta el backend con la ubicación obtenida y el radio activo, la
  paginación se reinicia a la página 0 y el selector de ciudad queda deshabilitado

#### Scenario: Cambiar el radio reinicia la paginación
- **WHEN** el usuario, con el filtro activo en la página 2, cambia el radio de 40 km a
  10 km
- **THEN** la app consulta de nuevo con el nuevo radio y la paginación vuelve a la
  página 0

#### Scenario: Permiso denegado
- **WHEN** el usuario activa "Cerca de mí" y deniega el permiso de ubicación
- **THEN** la app muestra un aviso de que la ubicación no está disponible, el control
  queda deshabilitado y el listado sin filtrar por ubicación se mantiene visible

#### Scenario: Geolocalización no disponible
- **WHEN** la app se sirve en un contexto sin geolocalización disponible
- **THEN** el control "Cerca de mí" se muestra deshabilitado con un aviso y no se
  intenta obtener la ubicación

#### Scenario: Desactivar el filtro de cercanía
- **WHEN** el usuario desactiva "Cerca de mí" con el filtro activo
- **THEN** la app vuelve al listado sin filtro de distancia, el selector de ciudad se
  habilita de nuevo y la paginación se reinicia a la página 0

### Requirement: Filtro de cercanía con geolocalización en el listado de raids
La pantalla de raids SHALL mostrar el control "Cerca de mí" con selector de radio
(10/25/40/55 km, inicial 40) que al activarse consulte el backend con la ubicación del
usuario y el radio, excluyente con el selector de ciudad y con reinicio de paginación en
cada cambio. Con el filtro activo, las raids SSE cuyo gimnasio supere el radio activo NO
SHALL agregarse a la lista visible, igual que con el filtro por ciudad.

#### Scenario: Filtrar raids cercanas
- **WHEN** el usuario activa "Cerca de mí" y concede el permiso de ubicación
- **THEN** la app consulta las raids activas con `lat`, `lng` y el radio activo, con la
  paginación reiniciada y el selector de ciudad deshabilitado

#### Scenario: Raid en tiempo real fuera del radio activo
- **WHEN** el usuario tiene el filtro de cercanía activo con radio 25 km y llega por SSE
  una raid cuyo gimnasio está a 30 km del punto del filtro
- **THEN** esa raid no aparece en la lista visible

#### Scenario: Raid en tiempo real dentro del radio activo
- **WHEN** el usuario tiene el filtro de cercanía activo con radio 25 km y llega por SSE
  una raid cuyo gimnasio está a 10 km del punto del filtro
- **THEN** esa raid se agrega a la lista visible

#### Scenario: Permiso denegado en raids
- **WHEN** el usuario deniega el permiso de ubicación al activar "Cerca de mí" en la
  pantalla de raids
- **THEN** la app muestra un aviso, el control queda deshabilitado y el listado sin
  filtro de ubicación se mantiene visible

### Requirement: Distancia visible en las tarjetas cuando el filtro de cercanía está activo
Cuando el filtro de cercanía está activo, cada tarjeta de gimnasio y cada tarjeta de raid
SHALL mostrar la distancia devuelta por el backend (`distanceKm`) con 1 decimal y
suficiente contexto para interpretarse (por ejemplo, "3,2 km"). Sin el filtro activo, las
tarjetas SHALL mantener su presentación actual, sin distancia.

#### Scenario: Distancia en tarjeta de gimnasio
- **WHEN** el usuario consulta el listado de gimnasios con el filtro de cercanía activo
- **THEN** cada tarjeta de gimnasio muestra su distancia en kilómetros con 1 decimal

#### Scenario: Distancia en tarjeta de raid
- **WHEN** el usuario consulta el listado de raids con el filtro de cercanía activo
- **THEN** cada tarjeta de raid muestra la distancia a su gimnasio en kilómetros con
  1 decimal

#### Scenario: Sin distancia cuando no hay filtro
- **WHEN** el usuario consulta cualquier listado sin el filtro de cercanía activo
- **THEN** las tarjetas no muestran distancia