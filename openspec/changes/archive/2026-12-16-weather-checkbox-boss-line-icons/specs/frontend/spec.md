# Spec Delta

## MODIFIED Requirements

### Requirement: Formulario de la raid
El sistema SHALL exponer un formulario con los campos: jefe de incursión, nivel, tipo (normal/oscuro), color del gimnasio, clima, ronda, hora y cantidad confirmados. El selector de nivel muestra la descripción del nivel (por ejemplo "Nivel 3", "MEGA" o "ELITE") y el formulario no precarga ningún nivel a partir del gimnasio seleccionado.

El campo "Clima" SHALL presentarse como un checkbox etiquetado "Clima potenciado" dentro de la card del jefe, junto a los checkboxes "Shiny" y "Oscuro", en lugar de un campo de texto libre.

Las opciones del selector "Color del gimnasio" SHALL mostrarse sin emojis (solo el nombre del color); los emojis de color se reservan exclusivamente para la línea de gimnasio del texto generado.

Los campos "Ronda" y "Cantidad confirmados" SHALL tener valor por defecto 1, SHALL admitir solo números enteros dentro de sus rangos válidos y SHALL rechazar texto; un valor inválido SHALL impedir generar el texto y mostrar un mensaje de error junto al campo.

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
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Generar formato" permanece deshabilitado

#### Scenario: Confirmados fuera de rango
- **WHEN** el usuario introduce en "Cantidad confirmados" un valor menor que 1 o mayor que 20
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Generar formato" permanece deshabilitado

#### Scenario: Ronda y confirmados no admiten texto
- **WHEN** el usuario intenta introducir texto o letras en "Ronda" o "Cantidad confirmados" (escribiendo o pegando)
- **THEN** el campo rechaza el valor no numérico, se marca como inválido y el botón "Generar formato" permanece deshabilitado

### Requirement: Generar texto formateado de la raid
El sistema SHALL generar un texto formateado con la información de la raid a partir de los datos del formulario, listo para copiar y compartir.

Las líneas de ronda y de cantidad confirmados SHALL incluirse siempre en el texto generado, dado que ambos campos solo admiten valores entre 1 y su máximo. La URL del mapa es opcional: esa línea solo se incluye cuando el usuario la activa. El texto generado NO SHALL incluir ninguna línea de clima.

El nombre del jefe en la línea de jefe SHALL empezar con mayúscula inicial.

#### Scenario: Texto con los campos principales
- **WHEN** el usuario pulsa "Generar formato" con un gimnasio, un jefe, un nivel, una hora y un color seleccionados
- **THEN** el texto generado contiene, en orden: el título "*RAID POKEMON GO BARRANCABERMEJA*", la línea de nivel, la línea de jefe de raid, la línea de lugar (dirección), la línea de gimnasio (nombre + emoji de color), la línea de hora y la línea de coordenadas, seguida de la línea de confirmación

#### Scenario: Ronda y confirmados siempre incluidos
- **WHEN** el usuario pulsa "Generar formato" con los valores por defecto de ronda (1) y confirmados (1)
- **THEN** el texto incluye las líneas "Ronda: 1" y "Confirmados: 1"

#### Scenario: Secciones opcionales incluidas
- **WHEN** el usuario activa "URL mapa"
- **THEN** el texto incluye la línea de URL mapa, además de las líneas de ronda y cantidad confirmados, y no incluye ninguna línea de clima

#### Scenario: Secciones opcionales omitidas
- **WHEN** el usuario no activa "URL mapa"
- **THEN** el texto no incluye la línea de URL mapa, pero sí incluye las líneas de ronda y cantidad confirmados, y no incluye ninguna línea de clima

#### Scenario: Jefe oscuro y shiny
- **WHEN** el usuario selecciona un jefe con tipo Oscuro y activa shiny
- **THEN** la línea de jefe de raid incluye el sufijo " oscuro" y el símbolo "✨"

#### Scenario: Nombre del jefe con mayúscula inicial
- **WHEN** el usuario selecciona un jefe de incursión y pulsa "Generar formato"
- **THEN** la línea de jefe de raid muestra el nombre del jefe con la primera letra en mayúscula

#### Scenario: Hora en formato 12 horas PM
- **WHEN** el usuario introduce la hora 21:30
- **THEN** la línea de hora muestra "9:30 PM"

#### Scenario: Hora en formato 12 horas AM
- **WHEN** el usuario introduce la hora 9:30
- **THEN** la línea de hora muestra "9:30 AM"

### Requirement: Copiar el texto al portapapeles
El sistema SHALL copiar el texto generado al portapapeles y avisar al usuario de la acción mediante un aviso (toast) que SHALL incluir una acción para cerrarlo manualmente.

#### Scenario: Copiar y avisar
- **WHEN** el usuario pulsa "Generar formato"
- **THEN** el texto generado se copia al portapapeles y se muestra un aviso (toast) indicando que fue copiado

#### Scenario: Cerrar el aviso de copiado
- **WHEN** el usuario pulsa la acción de cierre del aviso "Texto copiado al portapapeles"
- **THEN** el aviso desaparece de la pantalla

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
- **THEN** la zona de la card muestra el estado vacío existente (icono y mensaje "Selecciona un jefe de incursión")

### Requirement: Label flotante sobre el borde a la altura de referencia
El sistema SHALL presentar todos los campos de texto con la apariencia outline y su label flotante registrado como tal por el componente de formulario (no renderizado en línea dentro del campo), ubicado sobre el borde superior del campo con el notch del borde a su alrededor, a una altura de referencia de 49px según el diseño.

#### Scenario: Campos del formulario con label sobre el borde
- **WHEN** el usuario abre el formulario de la raid
- **THEN** cada campo de texto (ronda, hora, cantidad confirmados) muestra su label flotante sobre el borde superior del campo, a ~49px de altura, sin renderizar el label en línea junto al placeholder

#### Scenario: Placeholder al enfocar un campo vacío
- **WHEN** el usuario enfoca un campo de texto vacío
- **THEN** el label flota sobre el borde superior y el placeholder aparece dentro del campo

## ADDED Requirements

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
- **WHEN** el usuario desactiva "Clima potenciado" y pulsa "Generar formato"
- **THEN** la línea de jefe no incluye el símbolo "⬆️" ni ningún icono de clima