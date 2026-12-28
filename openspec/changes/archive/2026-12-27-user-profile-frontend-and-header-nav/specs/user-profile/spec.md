# Spec Delta

## ADDED Requirements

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
