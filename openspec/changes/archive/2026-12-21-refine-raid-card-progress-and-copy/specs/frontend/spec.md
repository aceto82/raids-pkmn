# Spec Delta

## MODIFIED Requirements

### Requirement: Confirmar y quitar asistencia desde la tarjeta
El sistema SHALL incluir en cada tarjeta de raid un botón que permita al usuario autenticado confirmar su asistencia y, una vez confirmado, quitarla. El botón SHALL mostrarse solo con su icono y expresar su acción en texto accesible (tooltip y etiqueta accesible), indicando la acción disponible según el estado. La cantidad de confirmados SHALL mostrarse como una barra de progreso de ancho completo, con el icono de grupo a la izquierda y el botón de confirmar a la derecha, con máximo 20 y color de relleno del primer tipo del jefe; el valor numérico SHALL exponerse solo a asistencias técnicas, sin texto visible del conteo. La hora de la raid SHALL seguir visible en la tarjeta. La cantidad de confirmados mostrada SHALL actualizarse en tiempo real cuando otros usuarios confirmen o quiten asistencia, sin requerir recargar la pantalla.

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

### Requirement: Badges de shiny y clima legibles en la tarjeta de raid
La tarjeta de raid SHALL mostrar el indicador shiny solo con su símbolo, el indicador de clima solo con su icono y el indicador de oscuro con el texto reducido a `Osc`; los textos completos (`Shiny`, `Potenciado por el clima`) SHALL expresarse como tooltip y etiqueta accesible, sin texto visible junto a cada indicador.

#### Scenario: Badge shiny legible
- **WHEN** una raid tiene el jefe shiny
- **THEN** la tarjeta muestra el indicador shiny solo con su símbolo, con buen contraste sobre la tarjeta y el texto completo accesible

#### Scenario: Badge de clima
- **WHEN** una raid tiene el clima potenciado
- **THEN** la tarjeta muestra el indicador de clima solo con su icono, con el texto completo accesible

#### Scenario: Badge de oscuro abreviado
- **WHEN** una raid tiene el jefe oscuro
- **THEN** la tarjeta muestra el indicador con el texto abreviado `Osc`

### Requirement: Modal de mapa al seleccionar una raid
El sistema SHALL abrir un modal con un mapa centrado en las coordenadas del gimnasio de la raid cuando el usuario haga clic en la tarjeta de la raid. El mapa SHALL usar el mismo mecanismo de incrustación de OpenStreetMap que el formulario. El clic en el botón de confirmar o en el botón de copiar NO SHALL abrir el modal.

#### Scenario: Abrir el modal de mapa
- **WHEN** un usuario hace clic en la tarjeta de una raid (fuera del botón de confirmar)
- **THEN** la app abre un modal con un mapa centrado en las coordenadas del gimnasio de la raid

#### Scenario: Clic en confirmar no abre el modal
- **WHEN** un usuario pulsa el botón de confirmar asistencia de una tarjeta
- **THEN** se procesa la confirmación y el modal de mapa no se abre

#### Scenario: Clic en copiar no abre el modal
- **WHEN** un usuario pulsa el botón de copiar de una tarjeta
- **THEN** se copia el texto y el modal de mapa no se abre

## ADDED Requirements

### Requirement: Copiar el texto formateado de la raid desde la tarjeta
La tarjeta de raid SHALL incluir un botón de copiar, solo con icono y con su acción expresada en tooltip y etiqueta accesible, que copie al portapapeles el mismo texto formateado para redes sociales que genera el formulario, sin incluir la línea de Mapa; si la raid no tiene nivel, el texto SHALL omitir la línea de nivel. Tras copiar, la app SHALL informar al usuario con un aviso.

#### Scenario: Copiar el texto de una raid
- **WHEN** un usuario pulsa el botón de copiar de una tarjeta
- **THEN** el texto formateado de la raid se copia al portapapeles y se muestra un aviso de confirmación

#### Scenario: Copiar una raid sin nivel
- **WHEN** un usuario pulsa copiar en una raid sin nivel
- **THEN** el texto copiado no incluye línea de nivel y el resto del formato se mantiene
