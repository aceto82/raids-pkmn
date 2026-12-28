# user-profile Specification

## Purpose

Define el perfil opcional del usuario autenticado asociado de forma estable al
`sub` de Keycloak: ciudad de preferencia y equipo de la cuenta principal en el
juego, consultables y actualizables únicamente por el propio usuario.

## Requirements

### Requirement: Consultar el perfil propio
El sistema SHALL exponer un endpoint autenticado `GET /api/v1/users/me` que
devuelve el perfil del usuario de la sesión. Si el usuario aún no ha guardado
ningún perfil, la respuesta SHALL ser HTTP 200 con un perfil vacío (ciudad y
equipo sin definir) y SHALL no crear ningún registro como efecto secundario de
la consulta.

#### Scenario: Consultar perfil existente
- **WHEN** un usuario autenticado consulta `GET /api/v1/users/me` y ya guardó ciudad y equipo
- **THEN** la respuesta es HTTP 200 con la ciudad de preferencia y el equipo guardados

#### Scenario: Consultar perfil nunca creado
- **WHEN** un usuario autenticado consulta `GET /api/v1/users/me` sin haber guardado nunca un perfil
- **THEN** la respuesta es HTTP 200 con ciudad y equipo sin definir y no se persiste ningún registro

#### Scenario: Consultar perfil sin autenticación
- **WHEN** un cliente no autenticado intenta consultar `GET /api/v1/users/me`
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Actualizar el perfil propio
El sistema SHALL exponer un endpoint autenticado `PATCH /api/v1/users/me` que
establece la ciudad de preferencia y el equipo del usuario de la sesión. La
actualización SHALL crear el perfil en la primera edición (upsert perezoso) y
actualizarlo en las siguientes. Un campo omitido o enviado con valor nulo SHALL
interpretarse como "sin definir". La identidad SHALL derivarse exclusivamente
de la sesión autenticada: el cuerpo de la petición no puede indicar otro
usuario.

#### Scenario: Crear el perfil en la primera edición
- **WHEN** un usuario autenticado sin perfil envía `PATCH /api/v1/users/me` con ciudad y equipo
- **THEN** el perfil se crea asociado a su cuenta y la respuesta es HTTP 200 con los valores guardados

#### Scenario: Actualizar un perfil existente
- **WHEN** un usuario autenticado con perfil envía `PATCH /api/v1/users/me` con nuevos valores
- **THEN** el perfil se actualiza y la respuesta es HTTP 200 con los nuevos valores

#### Scenario: Limpiar un campo opcional
- **WHEN** un usuario autenticado envía `PATCH /api/v1/users/me` omitiendo la ciudad o con `null`
- **THEN** la ciudad queda sin definir y la respuesta es HTTP 200 con el resto de valores intactos

#### Scenario: Actualizar perfil sin autenticación
- **WHEN** un cliente no autenticado intenta enviar `PATCH /api/v1/users/me`
- **THEN** la respuesta es HTTP 401 Unauthorized y no se persiste ningún perfil

### Requirement: Validar los datos del perfil
El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda
actualización cuya ciudad presente supere los 100 caracteres o sea solo
espacios en blanco, y todo equipo distinto de `red`, `yellow` o `blue`. En
todos los casos el perfil persistido SHALL no modificarse.

#### Scenario: Ciudad demasiado larga
- **WHEN** un usuario autenticado envía una ciudad de más de 100 caracteres
- **THEN** la respuesta es HTTP 400 y el perfil no se modifica

#### Scenario: Equipo no permitido
- **WHEN** un usuario autenticado envía un equipo distinto de `red`, `yellow` o `blue`
- **THEN** la respuesta es HTTP 400 y el perfil no se modifica

### Requirement: Asociar el perfil al identificador estable de Keycloak
El sistema SHALL asociar cada perfil al `sub` del ID token de Keycloak, no al
`preferred_username`. Un cambio de `preferred_username` SHALL no afectar al
perfil, y dos cuentas con el mismo `preferred_username` en momentos distintos
SHALL no compartir perfil. El sistema SHALL no exponer perfiles de otros
usuarios: no existe endpoint para consultar el perfil de un usuario distinto
del autenticado.

#### Scenario: El perfil sobrevive a un cambio de username
- **WHEN** el `preferred_username` de una cuenta cambia en Keycloak y el usuario consulta su perfil
- **THEN** la respuesta es HTTP 200 con la ciudad y el equipo guardados antes del cambio

#### Scenario: Perfiles aislados por cuenta
- **WHEN** un usuario autenticado consulta o actualiza su perfil
- **THEN** solo accede a los datos asociados a su propio `sub` de Keycloak

### Requirement: Pantalla de perfil del usuario en el frontend
El frontend SHALL exponer una pantalla `/perfil`, accesible desde la
navegación principal del header, para consultar y actualizar el perfil del
usuario autenticado (ciudad de preferencia y equipo). La pantalla SHALL
precargar el formulario con el perfil actual y SHALL enviar el guardado como
reemplazo completo de los dos campos: un campo vacío o «sin definir» SHALL
ser `null`. La pantalla SHALL no exponer el perfil de ningún otro usuario ni
mostrarse como disponible sin sesión.

#### Scenario: Abrir el perfil con valores guardados
- **WHEN** un usuario autenticado con ciudad y equipo guardados abre `/perfil`
- **THEN** el formulario muestra la ciudad y el equipo guardados

#### Scenario: Abrir el perfil sin haber guardado nunca
- **WHEN** un usuario autenticado sin perfil guardado abre `/perfil`
- **THEN** el formulario se muestra con ciudad y equipo sin definir, sin error

#### Scenario: Guardar el perfil
- **WHEN** un usuario autenticado edita ciudad y equipo y envía el formulario
- **THEN** la app guarda el perfil completo y confirma el guardado

#### Scenario: Limpiar un campo opcional desde la pantalla
- **WHEN** un usuario autenticado borra la ciudad (o deja el equipo en «sin definir») y guarda
- **THEN** la app envía ese campo como `null` y el resto de valores se conserva

#### Scenario: Fallo al cargar el perfil
- **WHEN** la consulta del perfil falla
- **THEN** la pantalla muestra un estado de error distinguible del perfil vacío, sin presentar el formulario como si no hubiera datos

#### Scenario: Fallo al guardar el perfil
- **WHEN** el guardado del perfil falla
- **THEN** la app muestra el error y conserva los valores introducidos en el formulario, sin navegar ni confirmar un guardado que no ocurrió

### Requirement: Validación del formulario de perfil
El frontend SHALL impedir el envío de un perfil cuya ciudad presente sea solo
espacios en blanco o supere los 100 caracteres, y SHALL restringir el equipo
a `red`, `yellow` o `blue` o a «sin definir», señalando el campo inválido
antes de llamar al backend. Cuando el backend rechaza el guardado, la app
SHALL mostrar el error y no considerar el perfil actualizado.

#### Scenario: Ciudad demasiado larga
- **WHEN** un usuario introduce una ciudad de más de 100 caracteres y envía el formulario
- **THEN** la app no envía la petición y señala el campo de ciudad

#### Scenario: Ciudad solo con espacios
- **WHEN** un usuario introduce una ciudad formada solo por espacios en blanco y envía el formulario
- **THEN** la app no envía la petición y señala el campo de ciudad

#### Scenario: El backend rechaza el guardado
- **WHEN** el usuario envía un perfil que el backend rechaza con un error de validación
- **THEN** la app muestra el error y el formulario conserva sus valores