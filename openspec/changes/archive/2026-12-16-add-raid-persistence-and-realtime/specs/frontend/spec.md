# Spec Delta

## ADDED Requirements

### Requirement: Publicar la raid desde el formulario
El sistema SHALL agregar al formulario de la raid un botón "Publicar raid" que guarde la raid en el backend y navegue a la pantalla de raids. El botón SHALL permanecer deshabilitado mientras el formulario sea inválido, igual que "Generar formato". Si el backend rechaza la publicación (por ejemplo, horario inválido), la app SHALL mostrar el mensaje de error sin navegar. El flujo de generar texto y copiar al portapapeles se mantiene intacto.

#### Scenario: Publicar raid válida
- **WHEN** el usuario completa el formulario válidamente y pulsa "Publicar raid"
- **THEN** la app envía la raid al backend y navega a la pantalla de raids

#### Scenario: Publicación rechazada por horario
- **WHEN** el usuario publica una raid y el backend la rechaza porque la hora es inválida
- **THEN** la app muestra el mensaje de error del backend y permanece en el formulario

#### Scenario: Formulario inválido
- **WHEN** el formulario tiene campos inválidos o incompletos
- **THEN** el botón "Publicar raid" permanece deshabilitado

### Requirement: Pantalla de raids convocadas
El sistema SHALL exponer una nueva pantalla `/raids`, accesible desde la navegación principal, que liste las raids activas obtenidas del backend. Cada raid SHALL mostrarse en una tarjeta que combina el diseño de las tarjetas de Pokémon y de gimnasios, incluyendo: imagen y nombre del jefe (con indicadores shiny/oscuro), nivel, nombre y dirección del gimnasio, hora establecida y cantidad de confirmados. Cuando no haya raids activas, la pantalla SHALL mostrar un estado vacío con un mensaje claro.

#### Scenario: Ver raids activas
- **WHEN** un usuario autenticado abre la pantalla de raids
- **THEN** la app muestra una tarjeta por cada raid activa con sus datos principales

#### Scenario: Sin raids activas
- **WHEN** la pantalla de raids se abre y no hay raids activas
- **THEN** la app muestra un estado vacío con un mensaje indicando que no hay raids convocadas

#### Scenario: Navegación a raids
- **WHEN** un usuario navega por la aplicación
- **THEN** existe un enlace de navegación que lleva a la pantalla de raids

### Requirement: Confirmar y quitar asistencia desde la tarjeta
El sistema SHALL incluir en cada tarjeta de raid un botón que permita al usuario autenticado confirmar su asistencia y, una vez confirmado, quitarla. La cantidad de confirmados mostrada SHALL actualizarse en tiempo real cuando otros usuarios confirmen o quiten asistencia, sin requerir recargar la pantalla.

#### Scenario: Confirmar asistencia desde la tarjeta
- **WHEN** un usuario pulsa el botón de confirmar en la tarjeta de una raid
- **THEN** la cantidad de confirmados incrementa y el botón pasa a mostrar la opción de quitar la confirmación

#### Scenario: Quitar asistencia desde la tarjeta
- **WHEN** un usuario pulsa el botón de quitar confirmación en la tarjeta de una raid
- **THEN** la cantidad de confirmados decrementa y el botón vuelve a mostrar la opción de confirmar

#### Scenario: Confirmación de otro usuario en tiempo real
- **WHEN** otro usuario confirma asistencia a una raid que está mostrada en la pantalla
- **THEN** la cantidad de confirmados de esa tarjeta se actualiza sin recargar la página

### Requirement: Modal de mapa al seleccionar una raid
El sistema SHALL abrir un modal con un mapa centrado en las coordenadas del gimnasio de la raid cuando el usuario haga clic en la tarjeta de la raid. El mapa SHALL usar el mismo mecanismo de incrustación de OpenStreetMap que el formulario. El clic en el botón de confirmar NO SHALL abrir el modal.

#### Scenario: Abrir el modal de mapa
- **WHEN** un usuario hace clic en la tarjeta de una raid (fuera del botón de confirmar)
- **THEN** la app abre un modal con un mapa centrado en las coordenadas del gimnasio de la raid

#### Scenario: Clic en confirmar no abre el modal
- **WHEN** un usuario pulsa el botón de confirmar asistencia de una tarjeta
- **THEN** se procesa la confirmación y el modal de mapa no se abre

### Requirement: Notificaciones de raids nuevas en tiempo real
El sistema SHALL mantener una conexión al stream de eventos SSE desde que el usuario inicia sesión. Cuando llegue el evento de raid creada: si el usuario está en la pantalla de raids, la app SHALL reflejar la nueva raid en la lista; si está en otra pantalla, SHALL mostrar una notificación. Si llegan varias notificaciones de raids nuevas en una ráfaga corta, la app SHALL mostrar una sola notificación indicando la cantidad de raids convocadas.

#### Scenario: Raid nueva estando en la pantalla de raids
- **WHEN** llega el evento de raid creada y el usuario está en la pantalla de raids
- **THEN** la nueva raid aparece en la lista sin recargar la página

#### Scenario: Raid nueva estando en otra pantalla
- **WHEN** llega el evento de raid creada y el usuario está en otra pantalla
- **THEN** la app muestra una notificación informando de la raid convocada

#### Scenario: Varias raids nuevas en ráfaga
- **WHEN** llegan varias notificaciones de raids nuevas en una ráfaga corta de tiempo
- **THEN** la app muestra una sola notificación indicando la cantidad de raids convocadas

### Requirement: Resincronización del stream de eventos
Tras una reconexión del stream de eventos SSE, la app SHALL volver a sincronizar la lista de raids con el estado actual del servidor para no perder eventos ocurridos durante la desconexión.

#### Scenario: Reconexión del stream
- **WHEN** la conexión al stream de eventos se pierde y se restablece
- **THEN** la app sincroniza la lista de raids con el estado actual del servidor

### Requirement: Navegación al inicio desde el header
El header SHALL incluir una opción para navegar a la pantalla de inicio (home), disponible desde cualquier pantalla de la aplicación.

#### Scenario: Navegar al home
- **WHEN** un usuario pulsa la opción de inicio del header
- **THEN** la app navega a la pantalla de inicio

### Requirement: Badges de shiny y clima legibles en la tarjeta de raid
La tarjeta de raid SHALL mostrar el indicador shiny sin un color de fondo que se confunda con el de la tarjeta, y el indicador de clima SHALL mostrar el texto "Potenciado por el clima" junto a un icono de clima.

#### Scenario: Badge shiny legible
- **WHEN** una raid tiene el jefe shiny
- **THEN** la tarjeta muestra el indicador shiny con buen contraste sobre la tarjeta

#### Scenario: Badge de clima
- **WHEN** una raid tiene el clima potenciado
- **THEN** la tarjeta muestra el texto "Potenciado por el clima" con su icono de clima

### Requirement: Eliminación de la raid por su creador
El backend SHALL indicar en cada raid si el usuario actual puede eliminarla (`canDelete`, verdadero solo para quien la creó). La tarjeta de raid SHALL mostrar un control de eliminación únicamente cuando el usuario actual sea el creador; al eliminarlo, la raid SHALL desaparecer de la lista sin recargar, y si el backend falla la app SHALL restaurar la tarjeta y mostrar un aviso.

#### Scenario: El creador ve la opción de eliminar
- **WHEN** un usuario ve en su lista una raid que él creó
- **THEN** la tarjeta muestra un control de eliminación

#### Scenario: No creador no ve la opción de eliminar
- **WHEN** un usuario ve una raid creada por otro
- **THEN** la tarjeta no muestra el control de eliminación

#### Scenario: Eliminar la propia raid
- **WHEN** el creador pulsa el control de eliminar y el backend confirma
- **THEN** la raid desaparece de la lista sin recargar la página

#### Scenario: Error al eliminar
- **WHEN** el creador pulsa eliminar y el backend falla
- **THEN** la app restaura la tarjeta y muestra un aviso de error