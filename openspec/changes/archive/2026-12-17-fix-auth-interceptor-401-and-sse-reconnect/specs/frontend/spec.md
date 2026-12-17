## MODIFIED Requirements

### Requirement: Autenticación fina
El sistema SHALL redirigir al usuario al login de Keycloak cuando una llamada a la API devuelve 401, y ofrecer una acción de cierre de sesión.

#### Scenario: Redirigir al login ante 401
- **WHEN** una llamada a la API devuelve HTTP 401
- **THEN** la app redirige el navegador al endpoint de login del backend

#### Scenario: El error 401 se propaga al llamador
- **WHEN** una llamada a la API devuelve HTTP 401 y la redirección al login está en curso
- **THEN** el error llega al canal de error del llamador (no como valor de éxito) y sus handlers de error actúan: p. ej. rollback de un update optimista, o permanecer en el formulario sin navegar como si la operación se hubiera completado

#### Scenario: Cerrar sesión
- **WHEN** un usuario autenticado pulsa "Cerrar sesión"
- **THEN** la app llama al endpoint de logout del backend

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

#### Scenario: Reconexión del stream tras un error de conexión
- **WHEN** la conexión al stream de eventos SSE se cierra por un error de conexión (p. ej. sesión caducada o caída del servidor)
- **THEN** la app restablece la conexión con reintentos acotados (intervalo creciente con tope) sin recargar la página y, una vez restablecida, se aplica la resincronización del stream de eventos
