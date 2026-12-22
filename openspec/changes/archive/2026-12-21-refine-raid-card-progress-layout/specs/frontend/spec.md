# Spec Delta

## MODIFIED Requirements

### Requirement: Confirmar y quitar asistencia desde la tarjeta
El sistema SHALL incluir en cada tarjeta de raid un botón que permita al usuario autenticado confirmar su asistencia y, una vez confirmado, quitarla. El botón SHALL mostrarse solo con su icono y expresar su acción en texto accesible (tooltip y etiqueta accesible), indicando la acción disponible según el estado. La cantidad de confirmados SHALL mostrarse como una barra de progreso de ancho completo en la primera fila del pie de la tarjeta, con el icono de grupo a la izquierda y el botón de confirmar a la derecha, con máximo 20 y color de relleno del primer tipo del jefe; debajo de la barra SHALL mostrarse el conteo visible en formato `N de 20`, y el texto accesible completo SHALL seguir expuesto a asistencias técnicas. La hora de la raid SHALL seguir visible en la tarjeta. La cantidad de confirmados mostrada SHALL actualizarse en tiempo real cuando otros usuarios confirmen o quiten asistencia, sin requerir recargar la pantalla.

#### Scenario: Confirmar asistencia desde la tarjeta
- **WHEN** un usuario pulsa el botón de confirmar en la tarjeta de una raid
- **THEN** la cantidad de confirmados incrementa y el botón pasa a mostrar la opción de quitar la confirmación

#### Scenario: Quitar asistencia desde la tarjeta
- **WHEN** un usuario pulsa el botón de quitar confirmación en la tarjeta de una raid
- **THEN** la cantidad de confirmados decrementa y el botón vuelve a mostrar la opción de confirmar

#### Scenario: Confirmación de otro usuario en tiempo real
- **WHEN** otro usuario confirma asistencia a una raid que está mostrada en la pantalla
- **THEN** la barra de progreso de esa tarjeta se actualiza sin recargar la página

#### Scenario: Progreso de confirmados por encima del máximo
- **WHEN** la cantidad de confirmados supera el máximo de 20
- **THEN** la barra se muestra llena sin desbordar la tarjeta

#### Scenario: Conteo visible debajo de la barra
- **WHEN** una tarjeta muestra la cantidad de confirmados
- **THEN** el conteo se muestra debajo de la barra en formato `N de 20`

## ADDED Requirements

### Requirement: Icono del gimnasio con el color del equipo
La tarjeta de raid SHALL mostrar el icono del gimnasio con el color del equipo según el color del gimnasio de la raid: amarillo, azul o rojo para los equipos correspondientes, y un tono neutro cuando el color es blanco.

#### Scenario: Icono con el color del equipo
- **WHEN** una tarjeta muestra una raid con color de gimnasio amarillo, azul o rojo
- **THEN** el icono del gimnasio se muestra con el color correspondiente al equipo

#### Scenario: Icono neutro para color blanco
- **WHEN** una tarjeta muestra una raid con color de gimnasio blanco
- **THEN** el icono del gimnasio se muestra con un tono neutro visible sobre la tarjeta
