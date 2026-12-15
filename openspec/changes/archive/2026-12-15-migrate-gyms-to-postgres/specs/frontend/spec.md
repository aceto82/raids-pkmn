# Spec Delta

## REMOVED Requirements

### Requirement: Rellenar el formulario de la raid
**Reason**: El gimnasio ya no incluye nivel de raid, por lo que el scenario de precarga del nivel desde el gimnasio deja de aplicar; además el selector de nivel pasa a mostrarse por descripción (los niveles incluyen MEGA y ELITE, sin número).
**Migration**: El nuevo requisito "Formulario de la raid" cubre el formulario con el selector de nivel por descripción y sin precarga.

## ADDED Requirements

### Requirement: Formulario de la raid
El sistema SHALL exponer un formulario con los campos: jefe de incursión, nivel, tipo (normal/oscuro), color del gimnasio, clima, ronda, hora y cantidad confirmados. El selector de nivel muestra la descripción del nivel (por ejemplo "Nivel 3", "MEGA" o "ELITE") y el formulario no precarga ningún nivel a partir del gimnasio seleccionado.

#### Scenario: Campo de jefe con búsqueda
- **WHEN** el usuario escribe un nombre en el campo de jefe
- **THEN** la app muestra una lista de Pokémon buscables por nombre y permite seleccionar uno

#### Scenario: Sprite del jefe seleccionado
- **WHEN** el usuario selecciona un jefe
- **THEN** el formulario muestra la imagen del jefe; si se activa el toggler "shiny", muestra la imagen shiny

#### Scenario: Selector de nivel por descripción
- **WHEN** el usuario abre el desplegable de nivel
- **THEN** la app muestra las opciones con la descripción del nivel (incluidas MEGA y ELITE) y permite seleccionar una

#### Scenario: Tipo de incursión
- **WHEN** el usuario selecciona el tipo "Oscuro"
- **THEN** la línea de jefe de raid del texto generado incluye el sufijo " oscuro"