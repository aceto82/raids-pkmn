# Spec Delta

## ADDED Requirements

### Requirement: Filtrar gimnasios por ciudad desde la pantalla
La pantalla de gimnasios SHALL mostrar un selector de ciudad alimentado por el endpoint
de ciudades del backend, con una opción "todas las ciudades" (sin filtro) y una opción
por cada ciudad devuelta. Al elegir una ciudad, la app SHALL consultar el backend con ese
parámetro, combinándolo con la búsqueda de texto existente, y SHALL reiniciar la
paginación a la página 0. Si la carga de ciudades falla, la app SHALL informar del error
en lugar de mostrar un selector vacío sin aviso.

#### Scenario: Selector de ciudad alimentado por el backend
- **WHEN** un usuario autenticado abre la pantalla de gimnasios
- **THEN** el selector muestra una opción por cada ciudad devuelta por el endpoint de
  ciudades, además de la opción sin filtro

#### Scenario: Filtrar gimnasios por ciudad
- **WHEN** un usuario elige una ciudad en el selector
- **THEN** la app muestra únicamente los gimnasios de esa ciudad, consultados al backend
  con el parámetro de ciudad

#### Scenario: Filtrar por ciudad combinando búsqueda
- **WHEN** un usuario ha escrito un término de búsqueda y elige una ciudad
- **THEN** la app muestra únicamente los gimnasios de esa ciudad que coinciden con el
  término de búsqueda

#### Scenario: Cambio de ciudad reinicia la paginación
- **WHEN** un usuario elige una ciudad estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de los resultados filtrados por ciudad

#### Scenario: Fallo al cargar las ciudades
- **WHEN** la carga del catálogo de ciudades falla
- **THEN** la app informa del error en lugar de mostrar un selector vacío sin aviso

### Requirement: Filtrar raids por ciudad desde la pantalla
La pantalla de raids SHALL mostrar un selector de ciudad alimentado por el mismo
endpoint de ciudades, con una opción "todas las ciudades" (sin filtro). Al elegir una
ciudad, la app SHALL consultar el backend con ese parámetro y SHALL reiniciar la
paginación a la página 0. Los eventos del stream SSE SHALL seguir actualizando la lista
visible sin recargar la pantalla, y una raid notificada en tiempo real cuya ciudad no
coincida con el filtro activo no SHALL aparecer en la lista visible.

#### Scenario: Filtrar raids por ciudad
- **WHEN** un usuario elige una ciudad en el selector de la pantalla de raids
- **THEN** la app muestra únicamente las raids activas de gimnasios de esa ciudad,
  consultadas al backend con el parámetro de ciudad

#### Scenario: Cambio de ciudad reinicia la paginación
- **WHEN** un usuario elige una ciudad estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de las raids filtradas por ciudad

#### Scenario: Raid en tiempo real fuera del filtro activo
- **WHEN** el stream SSE notifica una raid nueva de una ciudad distinta a la filtrada
  activamente
- **THEN** la lista visible no muestra esa raid

#### Scenario: Raid en tiempo real dentro del filtro activo
- **WHEN** el stream SSE notifica una raid nueva de la ciudad filtrada activamente
- **THEN** la lista visible se actualiza sin recargar la pantalla
