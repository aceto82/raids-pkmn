# Spec Delta

## ADDED Requirements

### Requirement: Card del jefe de incursión
El sistema SHALL mostrar la card del jefe seleccionado siguiendo el diseño de referencia (Pokédex de la comunidad, nodo `679-12481`): número de Pokédex formateado como `N°001`, nombre en negrita, una pill por tipo con su icono y su color, y un panel lateral redondeado con el color del tipo, una marca de agua del tipo y el sprite (ilustración oficial) centrado. La card NO SHALL incluir el icono de corazón del diseño de referencia.

#### Scenario: Card con los datos del jefe
- **WHEN** el usuario selecciona un jefe de incursión
- **THEN** la card muestra el número de Pokédex, el nombre, una pill por tipo con su icono y color, y el sprite oficial centrado en el panel lateral coloreado con la marca de agua del tipo

#### Scenario: Toggler shiny con ilustración oficial shiny
- **WHEN** el usuario activa el toggler "Shiny" con un jefe seleccionado
- **THEN** el panel lateral muestra la ilustración oficial shiny del jefe y al desactivarlo vuelve a la normal

#### Scenario: Sin icono de corazón
- **WHEN** la card del jefe se muestra
- **THEN** la card no incluye ningún icono de corazón ni de favorito

#### Scenario: Estado vacío sin jefe seleccionado
- **WHEN** el usuario aún no ha seleccionado un jefe de incursión
- **THEN** la zona de la card muestra el estado vacío existente (icono y mensaje "Selecciona un jefe de incursión")