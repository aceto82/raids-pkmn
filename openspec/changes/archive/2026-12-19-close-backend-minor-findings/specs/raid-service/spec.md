# Spec Delta

## MODIFIED Requirements

### Requirement: Rechazar cuerpos de creación de raid inválidos con 400
El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda petición de creación de raid cuyo cuerpo incumpla las restricciones de sus campos: campos obligatorios ausentes (`gymId`, `levelId`, `raidTime`, `bossName` no vacío, `gymColor`), longitudes máximas (`bossName` 255 caracteres, `gymColor` 10 caracteres), valores no permitidos (`gymColor` distinto de `blue`, `red`, `yellow` o `white`), rangos (`bossId` positivo, `round` entre 1 y 6, `initialConfirmed` entre 1 y 20) y como máximo 2 tipos de jefe. En todos los casos la raid no se persiste.

#### Scenario: Crear raid sin un campo obligatorio
- **WHEN** un usuario autenticado intenta crear una raid con un cuerpo que omite un campo obligatorio (p. ej. `bossName` o `gymColor` nulos)
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Ronda fuera de rango
- **WHEN** un usuario autenticado intenta crear una raid con `round` menor que 1 o mayor que 6
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Confirmados iniciales fuera de rango
- **WHEN** un usuario autenticado intenta crear una raid con `initialConfirmed` menor que 1 o mayor que 20
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Identificador de jefe no positivo
- **WHEN** un usuario autenticado intenta crear una raid con `bossId` no positivo
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Nombre del jefe demasiado largo
- **WHEN** un usuario autenticado intenta crear una raid con `bossName` de más de 255 caracteres
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Color del gimnasio ausente o demasiado largo
- **WHEN** un usuario autenticado intenta crear una raid con `gymColor` nulo o de más de 10 caracteres
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Color del gimnasio no permitido
- **WHEN** un usuario autenticado intenta crear una raid con un `gymColor` que no es `blue`, `red`, `yellow` ni `white` (p. ej. `"morado"`)
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

#### Scenario: Demasiados tipos de jefe
- **WHEN** un usuario autenticado intenta crear una raid con más de 2 tipos de jefe
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste