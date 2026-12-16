# Spec Delta: frontend

## MODIFIED Requirements

### Requirement: Formulario de la raid
El sistema SHALL exponer un formulario con los campos: jefe de incursión, nivel, tipo (normal/oscuro), color del gimnasio, clima, ronda, hora y cantidad confirmados. El selector de nivel muestra la descripción del nivel (por ejemplo "Nivel 3", "MEGA" o "ELITE") y el formulario no precarga ningún nivel a partir del gimnasio seleccionado.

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

Las líneas de ronda y de cantidad confirmados SHALL incluirse siempre en el texto generado, dado que ambos campos solo admiten valores entre 1 y su máximo. El clima y la URL del mapa siguen siendo opcionales: esas líneas solo se incluyen cuando el usuario las activa.

#### Scenario: Texto con los campos principales
- **WHEN** el usuario pulsa "Generar formato" con un gimnasio, un jefe, un nivel, una hora y un color seleccionados
- **THEN** el texto generado contiene, en orden: el título "*RAID POKEMON GO BARRANCABERMEJA*", la línea de nivel, la línea de jefe de raid, la línea de lugar (dirección), la línea de gimnasio (nombre + emoji de color), la línea de hora y la línea de coordenadas, seguida de la línea de confirmación

#### Scenario: Ronda y confirmados siempre incluidos
- **WHEN** el usuario pulsa "Generar formato" con los valores por defecto de ronda (1) y confirmados (1)
- **THEN** el texto incluye las líneas "Ronda: 1" y "Confirmados: 1"

#### Scenario: Secciones opcionales incluidas
- **WHEN** el usuario activa el clima y activa "URL mapa"
- **THEN** el texto incluye las líneas de clima y URL mapa, además de las líneas de ronda y cantidad confirmados

#### Scenario: Secciones opcionales omitidas
- **WHEN** el usuario no activa el clima ni "URL mapa"
- **THEN** el texto no incluye las líneas de clima ni de URL mapa, pero sí incluye las líneas de ronda y cantidad confirmados

#### Scenario: Jefe oscuro y shiny
- **WHEN** el usuario selecciona un jefe con tipo Oscuro y activa shiny
- **THEN** la línea de jefe de raid incluye el sufijo " oscuro" y el símbolo "✨"

#### Scenario: Hora en formato 12 horas PM
- **WHEN** el usuario introduce la hora 21:30
- **THEN** la línea de hora muestra "9:30 PM"

#### Scenario: Hora en formato 12 horas AM
- **WHEN** el usuario introduce la hora 9:30
- **THEN** la línea de hora muestra "9:30 AM"