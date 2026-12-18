# Spec Delta

## MODIFIED Requirements

### Requirement: Formulario de la raid
El sistema SHALL exponer un formulario con los campos: jefe de incursión, nivel, tipo (normal/oscuro), color del gimnasio, clima, ronda, hora y cantidad confirmados. El selector de nivel muestra la descripción del nivel (por ejemplo "Nivel 3", "MEGA" o "ELITE") y el formulario no precarga ningún nivel a partir del gimnasio seleccionado.

El campo "Clima" SHALL presentarse como un checkbox etiquetado "Clima potenciado" dentro de la card del jefe, junto a los checkboxes "Shiny" y "Oscuro", en lugar de un campo de texto libre.

Las opciones del selector "Color del gimnasio" SHALL mostrarse sin emojis (solo el nombre del color); los emojis de color se reservan exclusivamente para la línea de gimnasio del texto generado.

Los campos "Ronda" y "Cantidad confirmados" SHALL tener valor por defecto 1, SHALL admitir solo números enteros dentro de sus rangos válidos y SHALL rechazar texto; un valor inválido SHALL impedir generar el texto y mostrar un mensaje de error junto al campo.

El campo "Hora" SHALL admitir únicamente valores con formato `HH:MM`; un valor que no cumpla el formato SHALL marcar el campo como inválido, mostrar un mensaje de error junto al campo e impedir generar el texto y publicar la raid, sin convertir el valor inválido en una hora por defecto.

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
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Generar formato" permanece deshabilitado

#### Scenario: Confirmados fuera de rango
- **WHEN** el usuario introduce en "Cantidad confirmados" un valor menor que 1 o mayor que 20
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y el botón "Generar formato" permanece deshabilitado

#### Scenario: Ronda y confirmados no admiten texto
- **WHEN** el usuario intenta introducir texto o letras en "Ronda" o "Cantidad confirmados" (escribiendo o pegando)
- **THEN** el campo rechaza el valor no numérico, se marca como inválido y el botón "Generar formato" permanece deshabilitado

#### Scenario: Hora con formato inválido
- **WHEN** el campo "Hora" contiene un valor que no cumple el formato `HH:MM` (por ejemplo, un navegador sin soporte de `type="time"` o un valor pegado)
- **THEN** el campo se marca como inválido, se muestra un mensaje de error y los botones "Generar formato" y "Publicar raid" permanecen deshabilitados

#### Scenario: Fallo al cargar el catálogo de niveles
- **WHEN** la petición del catálogo de niveles falla
- **THEN** la app informa al usuario del error en lugar de dejar el selector de nivel vacío sin aviso

### Requirement: Publicar la raid desde el formulario
El sistema SHALL agregar al formulario de la raid un botón "Publicar raid" que guarde la raid en el backend y navegue a la pantalla de raids. El botón SHALL permanecer deshabilitado mientras el formulario sea inválido, igual que "Generar formato". Si el backend rechaza la publicación (por ejemplo, horario inválido), la app SHALL mostrar el mensaje de error sin navegar. Al terminar la petición —con éxito o con error— el botón SHALL volver a su estado normal, de modo que no quede bloqueado indefinidamente si la navegación posterior a una publicación exitosa fallara. El flujo de generar texto y copiar al portapapeles se mantiene intacto.

#### Scenario: Publicar raid válida
- **WHEN** el usuario completa el formulario válidamente y pulsa "Publicar raid"
- **THEN** la app envía la raid al backend y navega a la pantalla de raids

#### Scenario: Publicación rechazada por horario
- **WHEN** el usuario publica una raid y el backend la rechaza porque la hora es inválida
- **THEN** la app muestra el mensaje de error del backend y permanece en el formulario

#### Scenario: Formulario inválido
- **WHEN** el formulario tiene campos inválidos o incompletos
- **THEN** el botón "Publicar raid" permanece deshabilitado

#### Scenario: Navegación fallida tras publicar
- **WHEN** la publicación tiene éxito pero la navegación a la pantalla de raids falla
- **THEN** el botón "Publicar raid" vuelve a su estado normal y el usuario puede reintentar la acción

## ADDED Requirements

### Requirement: Iconos autohospedados
Los iconos de la interfaz SHALL servirse desde el propio bundle de la aplicación (fuente autohospedada), sin depender de CDN externos en runtime. La app NO SHALL cargar fuentes de iconos desde dominios de terceros, y los iconos SHALL renderizarse con la misma semántica visual que antes (glyphs de Material Symbols).

#### Scenario: Iconos sin acceso a externos
- **WHEN** la aplicación se carga en un entorno sin acceso a dominios externos de fuentes
- **THEN** todos los iconos de la interfaz se renderizan correctamente desde la fuente autohospedada en el bundle

#### Scenario: Sin peticiones a CDN de fuentes
- **WHEN** se carga cualquier página de la aplicación
- **THEN** no se realiza ninguna petición a CDN externos para fuentes de iconos