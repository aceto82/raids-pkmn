# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Publicar la raid desde el formulario`
- TO: `### Requirement: Crear la raid desde el formulario`

## MODIFIED Requirements

### Requirement: Formulario de la raid
El sistema SHALL exponer un formulario con los campos: jefe de incursión, nivel, tipo (normal/oscuro), color del gimnasio, clima, ronda, hora y cantidad confirmados. El selector de nivel muestra la descripción del nivel (por ejemplo "Nivel 3", "MEGA" o "ELITE") y el formulario no precarga ningún nivel a partir del gimnasio seleccionado.

El campo "Clima" SHALL presentarse como un checkbox etiquetado "Clima potenciado" dentro de la card del jefe, junto a los checkboxes "Shiny" y "Oscuro", en lugar de un campo de texto libre.

Las opciones del selector "Color del gimnasio" SHALL mostrarse sin emojis (solo el nombre del color); los emojis de color se reservan exclusivamente para la línea de gimnasio del texto generado.

Los campos "Ronda" y "Cantidad confirmados" SHALL tener valor por defecto 1, SHALL admitir solo números enteros dentro de sus rangos válidos y SHALL rechazar texto; un valor inválido SHALL impedir crear la raid y mostrar un mensaje de error junto al campo.

El campo "Hora" SHALL admitir únicamente valores con formato `HH:MM`; un valor que no cumpla el formato SHALL marcar el campo como inválido, mostrar un mensaje de error junto al campo e impedir crear la raid, sin convertir el valor inválido en una hora por defecto.

Si la carga del catálogo de niveles falla, la app SHALL informar al usuario del error en lugar de mostrar el selector de nivel vacío sin aviso.

#### Scenario: Campo de jefe con búsqueda
- **WHEN** el usuario escribe un nombre en el campo de jefe
- **THEN** la app muestra una lista de Pokémon buscables por nombre y permite seleccionar uno

#### Scenario: Sprite del jefe seleccionado
- **WHEN** el usuario selecciona un jefe
- **THEN** el formulario muestra la imagen del jefe; si se activa el toggler "shiny", muestra la imagen shiny

#### Scenario: Selector de nivel por descripción
- **WHEN** el usuario abre el desplegable de nivel
- **THEN** la app muestra las opciones con la descripción del nivel (incluidas MEGA y ELITE) y permite seleccionar una

#### Scenario: Tipo de incursión
- **WHEN** el usuario selecciona el tipo "Oscuro"
- **THEN** la línea de jefe de raid del texto generado incluye el sufijo " oscuro"

#### Scenario: Clima como checkbox
- **WHEN** el usuario selecciona un jefe de incursión
- **THEN** la card del jefe muestra el checkbox "Clima potenciado" junto a los checkboxes "Shiny" y "Oscuro", desmarcado por defecto, y no existe ningún campo de texto para clima

#### Scenario: Opciones de color del gimnasio sin emoji
- **WHEN** el usuario abre el selector "Color del gimnasio"
- **THEN** las opciones se muestran como "Amarillo", "Azul", "Rojo" y "Blanco", sin emojis

#### Scenario: Valores por defecto de ronda y confirmados
- **WHEN** el usuario abre el formulario de la raid
- **THEN** los campos "Ronda" y "Cantidad confirmados" muestran el valor 1 precargado

#### Scenario: Ronda fuera de rango
- **WHEN** el usuario introduce en "Ronda" un valor menor que 1 o mayor que 6
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Crear raid" permanece deshabilitado

#### Scenario: Confirmados fuera de rango
- **WHEN** el usuario introduce en "Cantidad confirmados" un valor menor que 1 o mayor que 20
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Crear raid" permanece deshabilitado

#### Scenario: Ronda y confirmados no admiten texto
- **WHEN** el usuario intenta introducir texto o letras en "Ronda" o "Cantidad confirmados" (escribiendo o pegando)
- **THEN** el campo rechaza el valor no numérico, se marca como inválido y el botón "Crear raid" permanece deshabilitado

#### Scenario: Hora con formato inválido
- **WHEN** el campo "Hora" contiene un valor que no cumple el formato `HH:MM` (por ejemplo, un navegador sin soporte de `type="time"` o un valor pegado)
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Crear raid" permanece deshabilitado

#### Scenario: Fallo al cargar el catálogo de niveles
- **WHEN** la petición del catálogo de niveles falla
- **THEN** la app informa al usuario del error en lugar de dejar el selector de nivel vacío sin aviso

### Requirement: Card del jefe de incursión
El sistema SHALL mostrar la card del jefe seleccionado siguiendo el diseño de referencia (Pokédex de la comunidad, nodo `679-12481`): número de Pokédex formateado como `N°001`, nombre en negrita con la primera letra en mayúscula, una pill por tipo con su icono y su color, y un panel lateral redondeado con el color del tipo, una marca de agua del tipo y el sprite (ilustración oficial) centrado. La card NO SHALL incluir el icono de corazón del diseño de referencia.

#### Scenario: Card con los datos del jefe
- **WHEN** el usuario selecciona un jefe de incursión
- **THEN** la card muestra el número de Pokédex, el nombre con la primera letra en mayúscula, una pill por tipo con su icono y color, y el sprite oficial centrado en el panel lateral coloreado con la marca de agua del tipo

#### Scenario: Toggler shiny con ilustración oficial shiny
- **WHEN** el usuario activa el toggler "Shiny" con un jefe seleccionado
- **THEN** el panel lateral muestra la ilustración oficial shiny del jefe y al desactivarlo vuelve a la normal

#### Scenario: Sin icono de corazón
- **WHEN** la card del jefe se muestra
- **THEN** la card no incluye ningún icono de corazón ni de favorito

#### Scenario: Estado vacío sin jefe seleccionado
- **WHEN** el usuario aún no ha seleccionado un jefe de incursión
- **THEN** la card muestra un placeholder con la misma estructura que la card con jefe: zona izquierda con "N°---" y el mensaje "Selecciona un jefe de incursión", y panel lateral neutro con el icono de jefe centrado, sin toggles de "Shiny", "Oscuro" ni "Clima potenciado"

### Requirement: Crear la raid desde el formulario
El sistema SHALL exponer un único botón principal, "Crear raid", de tipo primario, que guarde la raid en el backend y navegue a la pantalla de raids. El formulario SHALL enviarse por su acción de envío (submit); si es inválido, la app SHALL marcar todos los campos como tocados, y el botón SHALL permanecer deshabilitado mientras sea inválido. Si el backend rechaza la creación, la app SHALL mostrar el error sin navegar, y al terminar la petición el botón SHALL volver a su estado normal. El formulario NO SHALL generar ni copiar texto formateado.

#### Scenario: Publicar raid válida
- **WHEN** el usuario completa el formulario válidamente y pulsa "Crear raid"
- **THEN** la app envía la raid al backend y navega a la pantalla de raids

#### Scenario: Publicación rechazada por horario
- **WHEN** el usuario crea una raid y el backend la rechaza porque la hora es inválida
- **THEN** la app muestra el mensaje de error del backend y permanece en el formulario

#### Scenario: Formulario inválido
- **WHEN** el formulario tiene campos inválidos o incompletos
- **THEN** el botón "Crear raid" permanece deshabilitado

#### Scenario: Navegación fallida tras publicar
- **WHEN** la publicación tiene éxito pero la navegación a la pantalla de raids falla
- **THEN** el botón "Crear raid" vuelve a su estado normal y el usuario puede reintentar la acción

### Requirement: Icono de clima potenciado en la línea de jefe
Cuando el checkbox "Clima potenciado" está activo, la línea de jefe del texto generado SHALL incluir el símbolo "⬆️" seguido del icono de clima correspondiente a cada tipo del jefe, con un máximo de dos iconos de clima; si los tipos del jefe comparten clima, el icono SHALL mostrarse una sola vez. Cuando el checkbox está inactivo, la línea de jefe NO SHALL incluir estos símbolos.

La correspondencia tipo → clima es: soleado/despejado (☀️): planta, fuego, tierra; parcialmente nublado (⛅): normal, roca; cielo cubierto (☁️): hada, lucha, veneno; viento (🌬️): volador, dragón, psíquico; lluvia (🌧️): agua, eléctrico, bicho; niebla (🌫️): siniestro, fantasma; nieve (❄️): hielo, acero.

#### Scenario: Jefe de un tipo con clima activo
- **WHEN** el usuario activa "Clima potenciado" con un jefe de tipo fuego seleccionado
- **THEN** la línea de jefe incluye "⬆️☀️" después del nombre (y de los sufijos " oscuro" y "✨" si aplican)

#### Scenario: Jefe de dos tipos con climas distintos
- **WHEN** el usuario activa "Clima potenciado" con un jefe de tipos agua y psíquico seleccionado
- **THEN** la línea de jefe incluye "⬆️🌧️🌬️", un icono por tipo

#### Scenario: Jefe de dos tipos con el mismo clima
- **WHEN** el usuario activa "Clima potenciado" con un jefe de tipos fuego y planta seleccionado
- **THEN** la línea de jefe incluye "⬆️☀️" una sola vez, sin repetir el icono

#### Scenario: Clima inactivo
- **WHEN** el usuario copia el texto desde la tarjeta de una raid con "Clima potenciado" desactivado
- **THEN** la línea de jefe no incluye el símbolo "⬆️" ni ningún icono de clima

### Requirement: Copiar el texto formateado de la raid desde la tarjeta
La tarjeta de raid SHALL incluir un botón de copiar, solo con icono y con su acción expresada en tooltip y etiqueta accesible, que copie al portapapeles el texto formateado para redes sociales de la raid —título, nivel, línea de jefe, lugar, gimnasio, hora en formato de 12 horas, coordenadas, ronda, confirmados y línea de confirmación—, sin incluir la línea de Mapa; si la raid no tiene nivel, el texto SHALL omitir la línea de nivel. Tras copiar, la app SHALL informar al usuario con un aviso.

#### Scenario: Copiar el texto de una raid
- **WHEN** un usuario pulsa el botón de copiar de una tarjeta
- **THEN** el texto formateado de la raid se copia al portapapeles y se muestra un aviso de confirmación

#### Scenario: Copiar una raid sin nivel
- **WHEN** un usuario pulsa copiar en una raid sin nivel
- **THEN** el texto copiado no incluye línea de nivel y el resto del formato se mantiene

## REMOVED Requirements

### Requirement: Generar texto formateado de la raid
**Reason**: El formulario de raid ya no genera el texto formateado: la acción queda únicamente en la vista de raids, en el botón de copiar de la tarjeta de raid.
**Migration**: El requisito "Copiar el texto formateado de la raid desde la tarjeta" cubre la generación y copia del texto desde la vista de raids, sin línea de Mapa.

### Requirement: Copiar el texto al portapapeles
**Reason**: La copia al portapapeles desde el formulario desaparece junto con el botón "Generar formato".
**Migration**: El requisito "Copiar el texto formateado de la raid desde la tarjeta" cubre la copia desde la vista de raids.
