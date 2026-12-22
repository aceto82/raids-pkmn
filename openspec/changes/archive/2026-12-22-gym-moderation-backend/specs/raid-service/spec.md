# Spec Delta

## ADDED Requirements

### Requirement: Crear raid solo en gimnasios ACTIVO
El sistema SHALL crear una raid únicamente sobre un gimnasio con estado `ACTIVO`. Un gimnasio `PENDIENTE` o `INACTIVO` SHALL rechazarse de la misma forma que un gimnasio inexistente.

#### Scenario: Crear raid en un gimnasio activo
- **WHEN** un usuario autenticado crea una raid con horario válido sobre un gimnasio `ACTIVO`
- **THEN** la raid se persiste y la respuesta es HTTP 201 con la raid creada

#### Scenario: Crear raid en un gimnasio pendiente
- **WHEN** un usuario autenticado intenta crear una raid sobre un gimnasio `PENDIENTE`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Crear raid en un gimnasio inactivo
- **WHEN** un usuario autenticado intenta crear una raid sobre un gimnasio `INACTIVO`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste
