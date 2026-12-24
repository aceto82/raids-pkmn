# Spec Delta

## ADDED Requirements

### Requirement: Invariantes del gimnasio garantizados en el dominio
El sistema SHALL rechazar la creación de un gimnasio cuyos campos incumplen
los invariantes del dominio, independientemente de la capa por la que entre
la petición.

#### Scenario: Campos obligatorios en blanco o demasiado largos
- **WHEN** se intenta crear un gimnasio con `name` o `address` en blanco o
  de más de 255 caracteres, o con `city` en blanco o de más de 100
  caracteres
- **THEN** la respuesta es HTTP 400 y el gimnasio no se crea

#### Scenario: Coordenadas fuera de rango o no finitas
- **WHEN** se intenta crear un gimnasio con latitud fuera de -90 a 90,
  longitud fuera de -180 a 180, o coordenadas no finitas (`NaN` o infinito)
- **THEN** la respuesta es HTTP 400 y el gimnasio no se crea

#### Scenario: Gimnasio válido sigue creándose
- **WHEN** un usuario autenticado crea un gimnasio con campos y coordenadas
  dentro de los invariantes
- **THEN** la respuesta es HTTP 201 y el gimnasio se crea en estado
  `PENDIENTE`

### Requirement: La moderación no admite datos inválidos
El sistema SHALL rechazar la edición de campos y el cambio de estado de un
gimnasio cuando incumplen los invariantes del dominio, sin alterar el
gimnasio persistido.

#### Scenario: Edición con coordenadas inválidas
- **WHEN** un administrador edita un gimnasio con coordenadas fuera de rango
  o no finitas
- **THEN** la respuesta es HTTP 400 y el gimnasio conserva sus datos previos

#### Scenario: Edición con campos en blanco
- **WHEN** un administrador edita un gimnasio dejando `name`, `address` o
  `city` en blanco
- **THEN** la respuesta es HTTP 400 y el gimnasio conserva sus datos previos

#### Scenario: Cambio de estado ausente
- **WHEN** un administrador intenta cambiar el estado de un gimnasio a un
  valor ausente
- **THEN** la respuesta es HTTP 400 y el estado del gimnasio no cambia
