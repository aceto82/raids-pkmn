# Spec Delta — raid-service

## MODIFIED Requirements

### Requirement: Listar raids activas
El sistema SHALL exponer un endpoint autenticado que devuelva las raids activas paginadas en servidor mediante `page` y `size`, con el tope máximo de elementos por página compartido con el resto de la API. La respuesta SHALL incluir metadatos de paginación planos. Cada raid SHALL incluir los datos del gimnasio, del jefe (nombre, tipos, shiny, oscuro), del nivel, la hora establecida, la cantidad de confirmados y si el usuario actual ha confirmado asistencia.

#### Scenario: Listar raids activas
- **WHEN** un usuario autenticado consulta las raids activas (hora establecida + 20 minutos posterior a la hora del servidor)
- **THEN** la respuesta es HTTP 200 con la primera página de raids activas, cada una con sus datos de gimnasio, jefe, nivel, hora y cantidad de confirmados, junto con los metadatos de paginación

#### Scenario: Raid inactiva excluida de la lista
- **WHEN** una raid cuya hora establecida hace más de 20 minutos sigue en la base de datos
- **THEN** esa raid no aparece en la lista de raids activas

#### Scenario: Indicar confirmación del usuario actual
- **WHEN** un usuario autenticado que ya confirmó asistencia consulta las raids
- **THEN** esa raid aparece en la lista con el indicador de que el usuario actual confirmó

#### Scenario: Listar raids activas paginadas
- **WHEN** un usuario autenticado consulta el listado de raids activas con `page=0` y `size=8`
- **THEN** la respuesta contiene hasta 8 raids activas ordenadas por hora establecida y los metadatos de paginación (página actual, tamaño, total de elementos y total de páginas)

#### Scenario: Tamaño de página por encima del tope
- **WHEN** un usuario autenticado consulta el listado de raids activas con un `size` mayor que el tope máximo compartido de la API
- **THEN** la respuesta devuelve como máximo el tope de elementos por página

### Requirement: Rechazar cuerpos de creación de raid inválidos con 400
El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda petición de creación de raid cuyo cuerpo incumpla las restricciones de sus campos: campos obligatorios ausentes (`gymId`, `levelId`, `raidTime`, `bossName` no vacío, `gymColor`), longitudes máximas (`bossName` 255 caracteres, `gymColor` 10 caracteres), rangos (`bossId` positivo, `round` entre 1 y 6, `initialConfirmed` entre 1 y 20) y como máximo 2 tipos de jefe. En todos los casos la raid no se persiste.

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

#### Scenario: Demasiados tipos de jefe
- **WHEN** un usuario autenticado intenta crear una raid con más de 2 tipos de jefe
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la raid no se persiste

## ADDED Requirements

### Requirement: Límite de raids activas por usuario
El sistema SHALL limitar cada usuario autenticado a un máximo de 20 raids activas (raids cuya hora establecida más 20 minutos sea posterior a la hora actual del servidor). Cuando el usuario ya tenga 20 raids activas, toda nueva petición de creación SHALL rechazarse con HTTP 409 y un mensaje de error descriptivo, sin persistir la raid. Las eliminaciones y la expiración por limpieza de retención SHALL liberar plaza para nuevas creaciones.

#### Scenario: Crear la vigésima primera raid activa
- **WHEN** un usuario autenticado con 19 raids activas publica una nueva raid válida
- **THEN** la raid se crea con éxito y queda como su vigésima raid activa

#### Scenario: Superar el límite de raids activas
- **WHEN** un usuario autenticado con 20 raids activas intenta publicar otra raid
- **THEN** la petición se rechaza con HTTP 409 y un mensaje indicando que alcanzó el máximo de raids activas, y la raid no se persiste

#### Scenario: Liberar plaza tras eliminar una raid
- **WHEN** un usuario con 20 raids activas elimina una de sus raids y a continuación publica otra
- **THEN** la nueva raid se crea con éxito