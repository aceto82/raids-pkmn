# Spec Delta

## ADDED Requirements

### Requirement: Crear raid solo con nivel activo
El sistema SHALL rechazar la creación de una raid cuyo nivel exista pero no tenga estado activo, de la misma forma que rechaza un nivel inexistente: HTTP 400 con un mensaje de error descriptivo y sin persistir la raid.

#### Scenario: Crear raid con nivel inactivo
- **WHEN** un usuario autenticado crea una raid indicando un nivel con estado inactivo (por ejemplo "Nivel 2" con estado "I")
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Crear raid con nivel activo
- **WHEN** un usuario autenticado crea una raid indicando un nivel con estado activo
- **THEN** la raid se persiste y la respuesta es HTTP 201 con la raid creada

### Requirement: Lecturas de raid solo resuelven niveles activos
El sistema SHALL resolver el nivel de una raid en las respuestas de detalle y listado únicamente cuando el nivel tenga estado activo; un nivel inactivo se trata como ausente en la respuesta, sin impedir la lectura de la raid.

#### Scenario: Raid histórica con nivel desactivado
- **WHEN** una raid ya persistida referencia un nivel que posteriormente quedó inactivo y un usuario autenticado consulta su detalle o el listado
- **THEN** la respuesta es HTTP 200 con la raid, sin incluir los datos del nivel

#### Scenario: Raid con nivel activo en el listado
- **WHEN** un usuario autenticado consulta el listado de raids activas y una raid referencia un nivel activo
- **THEN** la respuesta incluye los datos del nivel de esa raid
