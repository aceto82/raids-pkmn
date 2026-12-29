# frontend Specification

## Purpose

Definir el comportamiento de la aplicación web en Angular 22: seleccionar un gimnasio, rellenar los datos de la raid, generar un texto formateado y copiarlo al portapapeles, con autenticación fina y tema oscuro.

## Requirements

### Requirement: Listar y buscar gimnasios
El sistema SHALL mostrar una página inicial que liste los gimnasios obtenidos del backend en una cuadrícula responsiva paginada en servidor con 8 registros por página, permitiendo buscarlos por nombre o dirección contra todo el catálogo (búsqueda en servidor) y mantener el filtrado por ciudad disponible en la API. Cada tarjeta de gimnasio SHALL mostrar un acento visual discreto del color del equipo del gimnasio.

#### Scenario: Listar gimnasios
- **WHEN** un usuario autenticado abre la página inicial
- **THEN** la app muestra los gimnasios de la primera página (nombre, dirección, ciudad y coordenadas) en una cuadrícula de una columna en pantallas estrechas y de dos columnas en pantallas anchas

#### Scenario: Buscar gimnasio por nombre
- **WHEN** un usuario escribe un término en el campo de búsqueda
- **THEN** la app muestra los gimnasios de todo el catálogo cuyo nombre o dirección contiene ese término, sin distinguir mayúsculas de minúsculas

#### Scenario: Búsqueda reinicia la paginación
- **WHEN** un usuario escribe un término de búsqueda estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de los resultados de búsqueda

#### Scenario: Sin coincidencias
- **WHEN** un usuario escribe un término que no coincide con ningún gimnasio
- **THEN** la app muestra un mensaje de "no hay resultados" con un icono y una presentación visual cuidada

#### Scenario: Acento de color del equipo
- **WHEN** la página inicial muestra las tarjetas de gimnasio
- **THEN** cada tarjeta muestra un indicador visual discreto (punto o borde de acento) con el color de acento del tema, ya que el modelo de gimnasio no expone el color del equipo
### Requirement: Seleccionar gimnasio y pasar al formulario
El sistema SHALL permitir seleccionar un gimnasio y, al hacerlo, navegar a la página del formulario de la raid con ese gimnasio cargado.

#### Scenario: Seleccionar gimnasio
- **WHEN** un usuario selecciona un gimnasio de la lista
- **THEN** la app navega a la página del formulario y esta carga los datos de ese gimnasio

#### Scenario: Copiar coordenadas de un gimnasio
- **WHEN** un usuario pulsa el botón de copiar coordenadas de un gimnasio
- **THEN** las coordenadas del gimnasio se copian al portapapeles
### Requirement: Mostrar el gimnasio en el formulario
El sistema SHALL mostrar en el formulario el nombre del gimnasio, su dirección y un mapa centrado en sus coordenadas, incrustado mediante el endpoint de embedding de OpenStreetMap (`export/embed.html`), ya que la página principal de OpenStreetMap bloquea el framing con la CSP `frame-ancestors 'self'`.

#### Scenario: Mapa centrado en el gimnasio
- **WHEN** el usuario abre el formulario con un gimnasio seleccionado
- **THEN** el formulario muestra un mapa centrado en las coordenadas del gimnasio cargado desde el endpoint de embedding de OpenStreetMap, sin errores de Content Security Policy en la consola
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
### Requirement: Tema oscuro
El sistema SHALL permitir alternar entre el tema claro y el tema oscuro. La elección del usuario SHALL persistir entre recargas, y mientras no exista una elección guardada el tema SHALL seguir la preferencia del sistema (`prefers-color-scheme`).

#### Scenario: Alternar tema
- **WHEN** un usuario pulsa el botón de tema
- **THEN** la app cambia entre el tema claro y el tema oscuro

#### Scenario: Persistencia de la elección
- **WHEN** un usuario alterna el tema y recarga la aplicación
- **THEN** la app restaura el tema elegido antes de la recarga

#### Scenario: Seguir al sistema sin elección guardada
- **WHEN** no hay tema guardado y el sistema cambia su preferencia claro/oscuro
- **THEN** la app aplica el tema correspondiente a la nueva preferencia del sistema

#### Scenario: Elección guardada prevalece sobre el sistema
- **WHEN** hay un tema guardado y el sistema cambia su preferencia claro/oscuro
- **THEN** la app conserva el tema guardado y no lo sobrescribe
### Requirement: Retroalimentación visual interactiva en los gimnasios
El sistema SHALL dar retroalimentación visual al usuario al interactuar con el
botón "Seleccionar" de una tarjeta de gimnasio: al pasar el mouse sobre el
botón y al activarlo. El cuerpo de la tarjeta NO SHALL ser interactivo: hacer
clic fuera de los botones de la tarjeta no SHALL seleccionar el gimnasio.

#### Scenario: Hover sobre una tarjeta de gimnasio
- **WHEN** el usuario pasa el mouse sobre una tarjeta de gimnasio
- **THEN** la tarjeta no se eleva ni se desplaza (ya no es interactiva); la retroalimentación de hover aparece solo sobre el botón "Seleccionar"

#### Scenario: Click en una tarjeta de gimnasio
- **WHEN** el usuario hace clic en el cuerpo de una tarjeta de gimnasio fuera de los botones de la tarjeta
- **THEN** no se selecciona ningún gimnasio ni se navega

#### Scenario: Activar el botón de seleccionar
- **WHEN** el usuario pulsa el botón "Seleccionar" de una tarjeta de gimnasio
- **THEN** el botón muestra un efecto de pulsación breve antes de ejecutar la acción de seleccionar

#### Scenario: Sin retroalimentación en dispositivos táctiles
- **WHEN** el usuario usa la aplicación en un dispositivo sin mouse
- **THEN** el botón "Seleccionar" sigue respondiendo al toque con el efecto de pulsación, sin efectos de hover bloqueantes
### Requirement: Favicon de la aplicación
La aplicación SHALL servir un favicon SVG con las iniciales "RP" para evitar el error 404 del favicon y mostrar la identidad de la app en la pestaña del navegador.

#### Scenario: Favicon servido sin error
- **WHEN** el navegador carga la aplicación
- **THEN** se sirve el favicon SVG desde `public/` y la consola no registra un error 404 de favicon
### Requirement: Lenguaje visual fractal compartido
La aplicación SHALL aplicar en ambos temas un lenguaje visual híbrido: cabecera con fondo fractal-glass y acento violeta, superficies semitransparentes y radios redondeados para el buscador y las tarjetas de gimnasio, e inputs con botón primario de alto contraste en el formulario de raid. El tema claro SHALL derivarse del oscuro conservando el mismo lenguaje (acento violeta, radios, tipografía y estructura glass) con paleta de superficies clara.

#### Scenario: Cabecera con fractal-glass en oscuro
- **WHEN** un usuario abre la aplicación con el tema oscuro activo
- **THEN** la cabecera muestra un fondo fractal-glass (tiras de blur y gradiente sobre fondo oscuro) con acento violeta en la marca, y mantiene el toggle de tema y la acción de cierre de sesión

#### Scenario: Buscador y tarjetas en oscuro
- **WHEN** la página inicial se muestra con el tema oscuro activo
- **THEN** el buscador y las tarjetas de gimnasio usan superficies semitransparentes con radios redondeados y texto secundario apagado, conservando el acento de color del equipo y la retroalimentación hover/click

#### Scenario: Formulario oscuro
- **WHEN** el usuario abre el formulario de la raid con el tema oscuro activo
- **THEN** los campos usan superficies oscuras con placeholder visible y los botones siguen el lenguaje de referencia: primario claro con texto oscuro y secundario con contorno

#### Scenario: Tema claro derivado del oscuro
- **WHEN** un usuario cambia al tema claro
- **THEN** la interfaz conserva el mismo lenguaje visual (acento violeta, radios, tipografía Inter y cabecera fractal-glass con tinte claro), usando superficies claras derivadas del oscuro por inversión de las superposiciones
### Requirement: Label flotante sobre el borde a la altura de referencia
El sistema SHALL presentar todos los campos de texto con la apariencia outline y su label flotante registrado como tal por el componente de formulario (no renderizado en línea dentro del campo), ubicado sobre el borde superior del campo con el notch del borde a su alrededor, a una altura de referencia de 49px según el diseño.

#### Scenario: Campos del formulario con label sobre el borde
- **WHEN** el usuario abre el formulario de la raid
- **THEN** cada campo de texto (ronda, hora, cantidad confirmados) muestra su label flotante sobre el borde superior del campo, a ~49px de altura, sin renderizar el label en línea junto al placeholder

#### Scenario: Placeholder al enfocar un campo vacío
- **WHEN** el usuario enfoca un campo de texto vacío
- **THEN** el label flota sobre el borde superior y el placeholder aparece dentro del campo
### Requirement: Estilo visual unificado de los campos de texto
El estilo visual unificado SHALL incluir: superficie semitransparente, borde de 1px con opacidad del 10%, radio de 6px y placeholder en tipografía Inter de 15px con opacidad del 40%. El tratamiento SHALL aplicarse en el tema oscuro y en el tema claro, cuya paleta se deriva del oscuro con el mismo patrón de derivación del resto de la aplicación.

#### Scenario: Estilo en tema oscuro
- **WHEN** el usuario visualiza un campo de texto con el tema oscuro activo
- **THEN** el campo muestra superficie white al 5%, borde white al 10% y placeholder white al 40%

#### Scenario: Estilo en tema claro
- **WHEN** el usuario visualiza un campo de texto con el tema claro activo
- **THEN** el campo muestra el tratamiento equivalente derivado de la paleta clara (mismos radios, superficie y bordes semitransparentes sobre base clara)
### Requirement: Barra de búsqueda de gimnasios con atajo de teclado
La búsqueda de gimnasios SHALL presentarse como una barra de búsqueda sin label flotante, mostrando solo su placeholder, con un badge de atajo de teclado a la derecha. El sistema SHALL enfocar el campo de búsqueda cuando el usuario pulse Ctrl+K o Cmd+K, y el badge SHALL reflejar la plataforma (⌘ en macOS, Ctrl en el resto).

#### Scenario: Presentación de la barra de búsqueda
- **WHEN** el usuario abre la página inicial de gimnasios
- **THEN** el campo de búsqueda muestra únicamente su placeholder y el badge de atajo a la derecha, sin label flotante

#### Scenario: Focus por atajo de teclado
- **WHEN** el usuario pulsa Cmd+K (macOS) o Ctrl+K (otras plataformas) estando en la página inicial
- **THEN** el campo de búsqueda recibe el foco sin necesidad de clic

#### Scenario: Badge adaptativo por plataforma
- **WHEN** el usuario visualiza la barra de búsqueda en macOS
- **THEN** el badge muestra el símbolo ⌘ y la tecla K
- **WHEN** el usuario visualiza la barra de búsqueda en otras plataformas
- **THEN** el badge muestra Ctrl y la tecla K
### Requirement: Paginación de la lista de gimnasios
El sistema SHALL cargar la lista de gimnasios paginada en servidor con 8 registros por página y mostrar un paginador según el diseño de referencia: ventana de hasta 5 números de página, página activa resaltada como cuadrado relleno, raya separadora, total de páginas y chevron anterior/siguiente deshabilitados en los extremos. El paginador SHALL ocultarse cuando haya una sola página.

#### Scenario: Ocho registros por defecto
- **WHEN** el usuario abre la página inicial
- **THEN** la app solicita 8 gimnasios por página y el paginador muestra el total de páginas disponible

#### Scenario: Navegar por número de página
- **WHEN** el usuario pulsa un número de página del paginador
- **THEN** la lista muestra los gimnasios de esa página y el número activo queda resaltado

#### Scenario: Chevron anterior y siguiente
- **WHEN** el usuario pulsa el chevron siguiente
- **THEN** la app avanza a la página siguiente; el chevron anterior/siguiente se deshabilita en la primera/última página

#### Scenario: Paginador oculto con una sola página
- **WHEN** el resultado de la búsqueda tiene una sola página o ninguna
- **THEN** la app no muestra el paginador
### Requirement: Copiar coordenadas desde la tarjeta de gimnasio
La tarjeta de gimnasio SHALL presentar las coordenadas como el único elemento de copiado de su footer: un botón que muestra las coordenadas con su icono y lleva el tooltip `title="Copiar coordenadas"` y `aria-label="Copiar coordenadas"`. No SHALL existir ningún otro botón de copiado en la tarjeta.

#### Scenario: Copiar al hacer clic en las coordenadas
- **WHEN** un usuario pulsa el elemento de coordenadas de una tarjeta
- **THEN** las coordenadas del gimnasio se copian al portapapeles y se muestra un aviso indicando que fue copiado, sin navegar a la selección del gimnasio

#### Scenario: Tooltip y etiqueta accesible
- **WHEN** un usuario pasa el cursor o enfoca el elemento de coordenadas
- **THEN** el elemento muestra el tooltip "Copiar coordenadas" y expone la misma etiqueta accesible (`aria-label`)
### Requirement: Selects y panel desplegable con el lenguaje visual unificado
Los `mat-select` del formulario de la raid SHALL presentarse con la apariencia outline y el mismo tratamiento visual unificado que los campos de texto (49px, label flotante sobre el borde, borde y radio del tema), y su panel desplegable SHALL reflejar el mismo tema que el resto de la aplicación, en oscuro y en claro.

#### Scenario: Select con el tratamiento de los inputs
- **WHEN** el usuario abre el formulario de la raid
- **THEN** los selects de Nivel y Color del gimnasio muestran el mismo contenedor outline de 49px, label flotante sobre el borde y borde/radio del tema que los campos de texto, sin estilo legacy de subrayado

#### Scenario: Panel desplegable con el tema
- **WHEN** el usuario abre el panel desplegable de un select
- **THEN** el panel muestra la superficie del tema con borde de 1px y sombra coherente, las opciones usan los colores de texto del tema, la opción bajo el cursor se resalta con la superficie fuerte del tema y la opción seleccionada se marca con el acento

#### Scenario: Tema claro equivalente
- **WHEN** el usuario visualiza los selects y su panel desplegable con el tema claro activo
- **THEN** el campo y el panel muestran el tratamiento equivalente derivado de la paleta clara, con los mismos radios, superficies y bordes semitransparentes
### Requirement: Conservación del estado del listado de gimnasios entre navegaciones
El sistema SHALL conservar el estado de la última vista del listado de gimnasios cuando el usuario navega al formulario de la raid y vuelve: el texto del filtro de búsqueda, la página actual, la lista de gimnasios de esa página, el total de páginas y la posición de scroll. Al volver al listado, el sistema SHALL restaurar ese estado sin volver a solicitar la lista de gimnasios al servidor.

#### Scenario: Restaurar filtro y paginación al volver
- **WHEN** un usuario busca un término, navega a una página distinta de la 0, selecciona un gimnasio y vuelve al listado desde el formulario
- **THEN** el listado muestra el mismo término de búsqueda, la misma página activa, la misma lista de gimnasios y el mismo total de páginas que tenía antes de navegar, sin una nueva petición de listado al servidor

#### Scenario: Restaurar la posición de scroll suavemente
- **WHEN** el usuario vuelve al listado habiendo desplazado el scroll antes de navegar al formulario
- **THEN** el sistema desplaza la vista a la posición de scroll guardada de forma suave (scroll animado), no instantánea

#### Scenario: Primera visita sin estado guardado
- **WHEN** un usuario abre el listado por primera vez en la sesión, sin haber navegado antes al formulario
- **THEN** el sistema carga la primera página normalmente desde el servidor
### Requirement: Actualización del estado conservado al filtrar o paginar
El sistema SHALL actualizar el estado conservado del listado cuando el usuario cambia el término de búsqueda o navega a otra página: el cambio de búsqueda SHALL resetear a la página 0 y SHALL reemplazar el estado conservado con los resultados frescos del servidor; el cambio de página SHALL reemplazar el estado conservado con la lista y el total de páginas frescos del servidor.

#### Scenario: Nueva búsqueda reemplaza el estado conservado
- **WHEN** un usuario vuelve al listado con estado conservado y escribe un nuevo término de búsqueda
- **THEN** la app vuelve a la página 0, consulta al servidor con el nuevo término y reemplaza el estado conservado (filtro, página, lista y total de páginas) con los resultados nuevos

#### Scenario: Cambio de página reemplaza la lista conservada
- **WHEN** un usuario vuelve al listado con estado conservado y pulsa un número de página distinto de la actual
- **THEN** la app consulta al servidor por esa página y reemplaza el estado conservado con la lista y el total de páginas de esa página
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
### Requirement: Pantalla de raids convocadas
El sistema SHALL exponer una pantalla `/raids`, accesible desde la navegación principal, que liste las raids activas del backend con paginación en servidor (`page` y `size`) y un paginador. Cada raid SHALL mostrarse en una tarjeta con jefe (imagen, nombre, indicadores shiny/oscuro), nivel, gimnasio (nombre y dirección), hora y confirmados. Sin raids activas SHALL mostrarse un estado vacío. Los eventos del stream SSE SHALL seguir actualizando la lista visible sin recargar la pantalla.

#### Scenario: Ver raids activas
- **WHEN** un usuario autenticado abre la pantalla de raids
- **THEN** la app muestra una tarjeta por cada raid activa de la primera página con sus datos principales y un paginador si hay más de una página

#### Scenario: Navegar entre páginas de raids
- **WHEN** un usuario pulsa en la página siguiente del paginador de raids
- **THEN** la app consulta el backend con la nueva página y muestra sus raids activas

#### Scenario: Sin raids activas
- **WHEN** la pantalla de raids se abre y no hay raids activas
- **THEN** la app muestra un estado vacío con un mensaje indicando que no hay raids convocadas

#### Scenario: Navegación a raids
- **WHEN** un usuario navega por la aplicación
- **THEN** existe un enlace de navegación que lleva a la pantalla de raids

### Requirement: Confirmar y quitar asistencia desde la tarjeta
El sistema SHALL incluir en cada tarjeta de raid un botón que permita al usuario autenticado confirmar su asistencia y, una vez confirmado, quitarla. El botón SHALL mostrarse solo con su icono y expresar su acción en texto accesible (tooltip y etiqueta accesible), indicando la acción disponible según el estado. La cantidad de confirmados SHALL mostrarse como una barra de progreso de ancho completo en la primera fila del pie de la tarjeta, con el icono de grupo a la izquierda y el botón de confirmar a la derecha, con máximo 20 y color de relleno del color primario del tema; debajo de la barra SHALL mostrarse el conteo visible en formato `N de 20`, centrado bajo la barra, y el texto accesible completo SHALL seguir expuesto a asistencias técnicas. La hora de la raid SHALL seguir visible en la tarjeta. La cantidad de confirmados mostrada SHALL actualizarse en tiempo real cuando otros usuarios confirmen o quiten asistencia, sin requerir recargar la pantalla.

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
- **THEN** el conteo se muestra centrado debajo de la barra en formato `N de 20`

### Requirement: Icono del gimnasio con el color del equipo
La tarjeta de raid SHALL mostrar el icono del gimnasio con el color del equipo según el color del gimnasio de la raid: amarillo, azul o rojo para los equipos correspondientes, y un tono neutro cuando el color es blanco. El icono SHALL mostrarse dentro de un contenedor con fondo de botón normal que ocupe las dos filas de texto del gimnasio (nombre y dirección), con el glifo centrado en el contenedor.

#### Scenario: Icono con el color del equipo
- **WHEN** una tarjeta muestra una raid con color de gimnasio amarillo, azul o rojo
- **THEN** el icono del gimnasio se muestra con el color correspondiente al equipo

#### Scenario: Icono neutro para color blanco
- **WHEN** una tarjeta muestra una raid con color de gimnasio blanco
- **THEN** el icono del gimnasio se muestra con un tono neutro visible sobre la tarjeta

### Requirement: Modal de mapa al seleccionar una raid
El sistema SHALL abrir un modal con un mapa centrado en las coordenadas del
gimnasio de la raid cuando el usuario active el botón "Ver mapa" de la
tarjeta. El botón SHALL mostrarse solo con su icono y expresar su acción en
texto accesible (tooltip y etiqueta accesible). El mapa SHALL usar el mismo
mecanismo de incrustación de OpenStreetMap que el formulario. El clic en el
cuerpo de la tarjeta, en el botón de confirmar o en el botón de copiar NO
SHALL abrir el modal.

#### Scenario: Abrir el modal de mapa
- **WHEN** un usuario pulsa el botón "Ver mapa" de una tarjeta de raid
- **THEN** la app abre un modal con un mapa centrado en las coordenadas del gimnasio de la raid

#### Scenario: Clic en el cuerpo de la tarjeta no abre el modal
- **WHEN** un usuario hace clic en el cuerpo de una tarjeta de raid fuera de sus botones
- **THEN** el modal de mapa no se abre

#### Scenario: Clic en confirmar no abre el modal
- **WHEN** un usuario pulsa el botón de confirmar asistencia de una tarjeta
- **THEN** se procesa la confirmación y el modal de mapa no se abre

#### Scenario: Clic en copiar no abre el modal
- **WHEN** un usuario pulsa el botón de copiar de una tarjeta
- **THEN** se copia el texto y el modal de mapa no se abre

### Requirement: Copiar el texto formateado de la raid desde la tarjeta
La tarjeta de raid SHALL incluir un botón de copiar, solo con icono y con su acción expresada en tooltip y etiqueta accesible, que copie al portapapeles el texto formateado para redes sociales de la raid —título, nivel, línea de jefe, lugar, gimnasio, hora en formato de 12 horas, coordenadas, ronda, confirmados y línea de confirmación—, sin incluir la línea de Mapa; si la raid no tiene nivel, el texto SHALL omitir la línea de nivel. Tras copiar, la app SHALL informar al usuario con un aviso.

#### Scenario: Copiar el texto de una raid
- **WHEN** un usuario pulsa el botón de copiar de una tarjeta
- **THEN** el texto formateado de la raid se copia al portapapeles y se muestra un aviso de confirmación

#### Scenario: Copiar una raid sin nivel
- **WHEN** un usuario pulsa copiar en una raid sin nivel
- **THEN** el texto copiado no incluye línea de nivel y el resto del formato se mantiene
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

### Requirement: Configuración de entorno del build de producción
El build de producción del frontend SHALL usar su propia configuración de environment,
distinta de la de desarrollo, y el artefacto generado SHALL reflejar esa configuración
sin incluir URLs de desarrollo (localhost) horneadas. Mientras no exista un servidor de
producción, dicha configuración SHALL ser un placeholder explícito y documentado: llamadas
a la API como rutas relativas (mismo origen) y URL del frontend pendiente de completar
al desplegar.

#### Scenario: El build de producción usa su propio environment
- **WHEN** se construye el frontend en modo producción
- **THEN** el bundle generado refleja la configuración de environment de producción y no la de desarrollo

#### Scenario: Sin URLs de desarrollo horneadas en el artefacto
- **WHEN** se inspecciona el JavaScript generado por el build de producción
- **THEN** no contiene las URLs de desarrollo (ni `localhost:8080` ni `localhost:4200`)

#### Scenario: Llamadas a la API same-origin bajo el placeholder de producción
- **WHEN** la aplicación construida en modo producción realiza llamadas a la API
- **THEN** las URLs se resuelven como rutas relativas sobre el mismo origen, sin ningún origen absoluto de desarrollo

### Requirement: Redirección de rutas desconocidas
La aplicación SHALL redirigir cualquier URL que no corresponda a una ruta registrada a la página de inicio, en lugar de mostrar una página en blanco sin contenido ni mensaje.

#### Scenario: URL inválida navega al inicio
- **WHEN** el usuario navega a una URL que no coincide con ninguna ruta registrada (por ejemplo `/ruta-inexistente`)
- **THEN** la aplicación lo redirige a la página de inicio y muestra el listado de gimnasios

#### Scenario: Ruta raíz sin cambios
- **WHEN** el usuario navega a la ruta raíz
- **THEN** la aplicación muestra el listado de gimnasios, igual que antes de la redirección de rutas desconocidas

### Requirement: Consistencia de la búsqueda de Pokémon
La búsqueda de Pokémon por nombre SHALL mostrar exclusivamente los resultados de la última consulta enviada: una respuesta de una consulta anterior nunca SHALL sobrescribir los resultados de una consulta más reciente. El componente SHALL liberar sus suscripciones a servicios cuando se destruya, sin emitir resultados ni eventos posteriores a la destrucción.

#### Scenario: Respuesta vieja no sobrescribe a la nueva
- **GIVEN** el usuario escribe un término de búsqueda y se envía una consulta
- **WHEN** el usuario escribe un segundo término y la respuesta de la primera consulta llega después que la del segundo
- **THEN** los resultados mostrados corresponden a la segunda consulta y no a la primera

#### Scenario: Sin suscripciones huérfanas tras la destrucción
- **GIVEN** el componente de búsqueda está en uso con una consulta pendiente
- **WHEN** el componente se destruye antes de que llegue la respuesta
- **THEN** no se actualiza ningún estado ni se emite ningún evento por esa respuesta

### Requirement: Limpieza al destruir del estado async del listado de gimnasios

El sistema SHALL cancelar las búsquedas y peticiones pendientes del listado de gimnasios cuando el usuario abandona la pantalla antes de que se resuelvan, sin realizar peticiones huérfanas ni actualizar el estado después de la destrucción del componente.

#### Scenario: Navegación durante una búsqueda debounced pendiente

- **WHEN** el usuario escribe un término de búsqueda en el listado de gimnasios y navega a otra pantalla antes de que expire el debounce
- **THEN** el sistema no dispara la petición de búsqueda pendiente ni actualiza ningún estado tras la destrucción del componente

#### Scenario: Respuesta en vuelo al abandonar el listado

- **WHEN** el usuario navega a otra pantalla mientras una petición del listado de gimnasios está en vuelo
- **THEN** el sistema descarta la respuesta sin actualizar la lista ni los estados de carga o error después de la destrucción del componente

### Requirement: Iconos autohospedados

Los iconos de la interfaz SHALL servirse desde el propio bundle de la aplicación (fuente autohospedada), sin depender de CDN externos en runtime. La app NO SHALL cargar fuentes de iconos desde dominios de terceros, y los iconos SHALL renderizarse con la misma semántica visual que antes (glyphs de Material Symbols).

#### Scenario: Iconos sin acceso a externos

- **WHEN** la aplicación se carga en un entorno sin acceso a dominios externos de fuentes
- **THEN** todos los iconos de la interfaz se renderizan correctamente desde la fuente autohospedada en el bundle

#### Scenario: Sin peticiones a CDN de fuentes

- **WHEN** se carga cualquier página de la aplicación
- **THEN** no se realiza ninguna petición a CDN externos para fuentes de iconos

### Requirement: Tolerancia a eventos malformados del stream de eventos

El sistema SHALL procesar los eventos del stream SSE de forma tolerante: si un evento llega con un payload que no puede interpretarse (datos no válidos o forma inesperada), la app SHALL omitir ese evento y registrar un aviso, sin interrumpir la conexión ni el procesamiento de los eventos posteriores.

#### Scenario: Evento con payload inválido

- **WHEN** el stream entrega un evento cuyos datos no son un JSON válido
- **THEN** la app registra un aviso, omite ese evento y mantiene la conexión

#### Scenario: Eventos posteriores siguen funcionando

- **WHEN** después de omitir un evento malformado llega un evento válido del stream
- **THEN** la app lo procesa con normalidad (p. ej. actualiza la lista de raids o muestra la notificación)

### Requirement: Indicador visual del estado de la conexión en tiempo real

Cuando la conexión al stream de eventos no está activa después de haberse establecido al menos una vez, la app SHALL informar visualmente al usuario de que las actualizaciones en tiempo real están interrumpidas y de que se está intentando restablecer la conexión. El indicador SHALL desaparecer al restablecerse la conexión.

#### Scenario: La conexión cae tras haber estado activa

- **WHEN** la conexión al stream de eventos se cae después de haberse establecido
- **THEN** la app muestra un indicador visual informando de que las actualizaciones en tiempo real están interrumpidas

#### Scenario: Sin parpadeo en la carga inicial

- **WHEN** la app carga por primera vez y la conexión al stream aún no se ha establecido
- **THEN** la app no muestra el indicador (evita parpadeo antes del primer intento de conexión)

#### Scenario: La conexión se restablece

- **WHEN** la conexión al stream de eventos se restablece tras una caída
- **THEN** el indicador visual desaparece

### Requirement: Pausa del sondeo de respaldo cuando la pestaña está oculta

El sondeo de respaldo de la lista de raids (cada 60 segundos) SHALL pausarse mientras la pestaña del navegador esté oculta, y al volver a ser visible la app SHALL resincronizar la lista con el servidor antes de reanudar el sondeo, para no seguir consumiendo backend con la pestaña en segundo plano ni mostrar datos obsoletos al volver.

#### Scenario: El sondeo se pausa en segundo plano

- **WHEN** el usuario cambia a otra pestaña y transcurre el intervalo de 60 segundos
- **THEN** la app no realiza peticiones de sondeo al backend mientras la pestaña permanece oculta

#### Scenario: Resincronización al volver a la pestaña

- **WHEN** el usuario vuelve a la pestaña de la app después de haberla dejado oculta
- **THEN** la app resincroniza la lista de raids con el estado actual del servidor y reanuda el sondeo

#### Scenario: El stream SSE sigue siendo la vía principal

- **WHEN** la pestaña vuelve a ser visible y el stream SSE está conectado
- **THEN** la resincronización no duplica actualizaciones ya recibidas por el stream (la lista refleja el estado del servidor sin parpadeos ni entradas duplicadas)

### Requirement: Salida del stream SSE ante sesión caducada

Cuando la conexión al stream de eventos SSE recibe un 401 (sesión caducada o inexistente), la app SHALL cerrar la conexión y redirigir al navegador al login de Keycloak, en línea con el requisito "Autenticación fina", en lugar de reintentar la conexión indefinidamente. Los demás errores de la conexión conservan el comportamiento de reconexión con backoff acotado.

#### Scenario: 401 redirige al login sin reintentar

- **WHEN** el stream de eventos SSE recibe una respuesta 401
- **THEN** la app cierra la conexión, no programa ningún reintento y redirige al login de Keycloak

#### Scenario: Otros errores HTTP siguen con backoff

- **WHEN** el stream de eventos SSE recibe un error distinto de 401 (p. ej. 503)
- **THEN** la app aplica la reconexión con backoff acotado existente y muestra el indicador de conexión interrumpida

### Requirement: Filtrar gimnasios por ciudad desde la pantalla
La pantalla de gimnasios SHALL mostrar un selector de ciudad alimentado por el endpoint
de ciudades del backend, con una opción "todas las ciudades" (sin filtro) y una opción
por cada ciudad devuelta. Al elegir una ciudad, la app SHALL consultar el backend con ese
parámetro, combinándolo con la búsqueda de texto existente, y SHALL reiniciar la
paginación a la página 0. Si la carga de ciudades falla, la app SHALL informar del error
en lugar de mostrar un selector vacío sin aviso.

#### Scenario: Selector de ciudad alimentado por el backend
- **WHEN** un usuario autenticado abre la pantalla de gimnasios
- **THEN** el selector muestra una opción por cada ciudad devuelta por el endpoint de
  ciudades, además de la opción sin filtro

#### Scenario: Filtrar gimnasios por ciudad
- **WHEN** un usuario elige una ciudad en el selector
- **THEN** la app muestra únicamente los gimnasios de esa ciudad, consultados al backend
  con el parámetro de ciudad

#### Scenario: Filtrar por ciudad combinando búsqueda
- **WHEN** un usuario ha escrito un término de búsqueda y elige una ciudad
- **THEN** la app muestra únicamente los gimnasios de esa ciudad que coinciden con el
  término de búsqueda

#### Scenario: Cambio de ciudad reinicia la paginación
- **WHEN** un usuario elige una ciudad estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de los resultados filtrados por ciudad

#### Scenario: Fallo al cargar las ciudades
- **WHEN** la carga del catálogo de ciudades falla
- **THEN** la app informa del error en lugar de mostrar un selector vacío sin aviso

### Requirement: Filtrar raids por ciudad desde la pantalla
La pantalla de raids SHALL mostrar un selector de ciudad alimentado por el mismo
endpoint de ciudades, con una opción "todas las ciudades" (sin filtro). Al elegir una
ciudad, la app SHALL consultar el backend con ese parámetro y SHALL reiniciar la
paginación a la página 0. Los eventos del stream SSE SHALL seguir actualizando la lista
visible sin recargar la pantalla, y una raid notificada en tiempo real cuya ciudad no
coincida con el filtro activo no SHALL aparecer en la lista visible.

#### Scenario: Filtrar raids por ciudad
- **WHEN** un usuario elige una ciudad en el selector de la pantalla de raids
- **THEN** la app muestra únicamente las raids activas de gimnasios de esa ciudad,
  consultadas al backend con el parámetro de ciudad

#### Scenario: Cambio de ciudad reinicia la paginación
- **WHEN** un usuario elige una ciudad estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de las raids filtradas por ciudad

#### Scenario: Raid en tiempo real fuera del filtro activo
- **WHEN** el stream SSE notifica una raid nueva de una ciudad distinta a la filtrada
  activamente
- **THEN** la lista visible no muestra esa raid

#### Scenario: Raid en tiempo real dentro del filtro activo
- **WHEN** el stream SSE notifica una raid nueva de la ciudad filtrada activamente
- **THEN** la lista visible se actualiza sin recargar la pantalla

### Requirement: Filtro de cercanía con geolocalización en el listado de gimnasios
La pantalla de gimnasios SHALL mostrar un control "Cerca de mí" que al activarse obtenga
la ubicación del navegador y consulte el backend con `lat`, `lng` y el radio elegido
(10/25/40/55 km, inicial 40). Mientras esté activo, SHALL deshabilitar el selector de
ciudad, y cada cambio de filtro o radio SHALL reiniciar la paginación. Si el permiso es
denegado o la geolocalización no está disponible, el control SHALL deshabilitarse con
aviso y el resto del listado SHALL seguir funcionando.

#### Scenario: Activar el filtro de cercanía
- **WHEN** el usuario activa "Cerca de mí" y concede el permiso de ubicación
- **THEN** la app consulta el backend con la ubicación obtenida y el radio activo, la
  paginación se reinicia a la página 0 y el selector de ciudad queda deshabilitado

#### Scenario: Cambiar el radio reinicia la paginación
- **WHEN** el usuario, con el filtro activo en la página 2, cambia el radio de 40 km a
  10 km
- **THEN** la app consulta de nuevo con el nuevo radio y la paginación vuelve a la
  página 0

#### Scenario: Permiso denegado
- **WHEN** el usuario activa "Cerca de mí" y deniega el permiso de ubicación
- **THEN** la app muestra un aviso de que la ubicación no está disponible, el control
  queda deshabilitado y el listado sin filtrar por ubicación se mantiene visible

#### Scenario: Geolocalización no disponible
- **WHEN** la app se sirve en un contexto sin geolocalización disponible
- **THEN** el control "Cerca de mí" se muestra deshabilitado con un aviso y no se
  intenta obtener la ubicación

#### Scenario: Desactivar el filtro de cercanía
- **WHEN** el usuario desactiva "Cerca de mí" con el filtro activo
- **THEN** la app vuelve al listado sin filtro de distancia, el selector de ciudad se
  habilita de nuevo y la paginación se reinicia a la página 0

### Requirement: Filtro de cercanía con geolocalización en el listado de raids
La pantalla de raids SHALL mostrar el control "Cerca de mí" con selector de radio
(10/25/40/55 km, inicial 40) que al activarse consulte el backend con la ubicación del
usuario y el radio, excluyente con el selector de ciudad y con reinicio de paginación en
cada cambio. Con el filtro activo, las raids SSE cuyo gimnasio supere el radio activo NO
SHALL agregarse a la lista visible, igual que con el filtro por ciudad.

#### Scenario: Filtrar raids cercanas
- **WHEN** el usuario activa "Cerca de mí" y concede el permiso de ubicación
- **THEN** la app consulta las raids activas con `lat`, `lng` y el radio activo, con la
  paginación reiniciada y el selector de ciudad deshabilitado

#### Scenario: Raid en tiempo real fuera del radio activo
- **WHEN** el usuario tiene el filtro de cercanía activo con radio 25 km y llega por SSE
  una raid cuyo gimnasio está a 30 km del punto del filtro
- **THEN** esa raid no aparece en la lista visible

#### Scenario: Raid en tiempo real dentro del radio activo
- **WHEN** el usuario tiene el filtro de cercanía activo con radio 25 km y llega por SSE
  una raid cuyo gimnasio está a 10 km del punto del filtro
- **THEN** esa raid se agrega a la lista visible

#### Scenario: Permiso denegado en raids
- **WHEN** el usuario deniega el permiso de ubicación al activar "Cerca de mí" en la
  pantalla de raids
- **THEN** la app muestra un aviso, el control queda deshabilitado y el listado sin
  filtro de ubicación se mantiene visible

### Requirement: Distancia visible en las tarjetas cuando el filtro de cercanía está activo
Cuando el filtro de cercanía está activo, cada tarjeta de gimnasio y cada tarjeta de raid
SHALL mostrar la distancia devuelta por el backend (`distanceKm`) con 1 decimal y
suficiente contexto para interpretarse (por ejemplo, "3,2 km"). Sin el filtro activo, las
tarjetas SHALL mantener su presentación actual, sin distancia.

#### Scenario: Distancia en tarjeta de gimnasio
- **WHEN** el usuario consulta el listado de gimnasios con el filtro de cercanía activo
- **THEN** cada tarjeta de gimnasio muestra su distancia en kilómetros con 1 decimal

#### Scenario: Distancia en tarjeta de raid
- **WHEN** el usuario consulta el listado de raids con el filtro de cercanía activo
- **THEN** cada tarjeta de raid muestra la distancia a su gimnasio en kilómetros con
  1 decimal

#### Scenario: Sin distancia cuando no hay filtro
- **WHEN** el usuario consulta cualquier listado sin el filtro de cercanía activo
- **THEN** las tarjetas no muestran distancia

### Requirement: Crear gimnasios desde el frontend
El frontend SHALL ofrecer una pantalla de creación de gimnasios con nombre, dirección, ciudad y coordenadas elegidas en un mapa. Al enviar un formulario válido, SHALL crear el gimnasio y confirmar que quedó pendiente de aprobación.

#### Scenario: Crear un gimnasio válido
- **WHEN** un usuario autenticado completa el formulario con nombre, dirección, ciudad y una coordenada elegida en el mapa y envía
- **THEN** el frontend crea el gimnasio y muestra una confirmación indicando que quedó pendiente de aprobación

#### Scenario: Formulario de creación incompleto
- **WHEN** un usuario intenta enviar el formulario sin nombre, sin ciudad o sin coordenada elegida
- **THEN** el frontend no envía la petición y señala los campos obligatorios faltantes

#### Scenario: Límite diario de creación alcanzado
- **WHEN** un usuario envía el formulario y el backend responde que superó el límite diario de creación
- **THEN** el frontend muestra el mensaje de error del backend y el formulario conserva sus valores

#### Scenario: Coordenada fuera de rango
- **WHEN** el usuario introduce una latitud fuera de [-90, 90] o una longitud fuera de [-180, 180]
- **THEN** el frontend rechaza el envío y señala el campo de coordenada inválido

### Requirement: Elegir la ubicación en el mapa
El formulario de gimnasio SHALL permitir elegir la ubicación haciendo clic en
un mapa interactivo, mostrando un marcador en el punto elegido que se puede
arrastrar para afinar la coordenada. El mapa SHALL ser operable con teclado
(desplazamiento y zoom) y los campos numéricos de latitud y longitud SHALL
seguir disponibles como alternativa para fijar la ubicación sin usar el mapa.

#### Scenario: Elegir la ubicación con un clic en el mapa
- **WHEN** un usuario hace clic en el mapa del formulario
- **THEN** el formulario adopta la coordenada del clic y muestra un marcador en ese punto

#### Scenario: Afinar la ubicación arrastrando el marcador
- **WHEN** un usuario arrastra el marcador del mapa a otra posición
- **THEN** el formulario actualiza la coordenada a la nueva posición del marcador

#### Scenario: Campos numéricos y mapa sincronizados
- **WHEN** el usuario edita la latitud o la longitud en los campos numéricos
- **THEN** el mapa reubica el marcador en la coordenada indicada

#### Scenario: Desplazar y hacer zoom con teclado
- **WHEN** el usuario enfoca el mapa y pulsa las teclas de dirección o +/−
- **THEN** el mapa se desplaza o cambia de zoom sin necesidad de ratón

### Requirement: Liberar el mapa al salir del formulario de gimnasio
El mapa interactivo del formulario de gimnasio SHALL liberar sus recursos al
dejarse de usar, y no SHALL inicializarse si la salida ocurre mientras el mapa
aún se está cargando.

#### Scenario: Salir del formulario con el mapa ya cargado
- **WHEN** el usuario cierra o navega fuera del formulario con el mapa ya inicializado
- **THEN** el mapa y sus listeners se liberan y no queda ningún mapa activo

#### Scenario: Salir del formulario mientras el mapa se carga
- **WHEN** el usuario cierra o navega fuera del formulario antes de que el mapa termine de cargarse
- **THEN** no se inicializa ningún mapa sobre el contenedor abandonado

#### Scenario: Dirección y ciudad desde la coordenada
- **WHEN** el usuario fija la ubicación en el mapa y el servicio de geocodificación inversa encuentra una dirección
- **THEN** el formulario rellena automáticamente la dirección y la ciudad, manteniéndolas editables

#### Scenario: Sin dirección disponible para la coordenada
- **WHEN** el usuario fija la ubicación en el mapa y no se encuentra dirección para esa coordenada
- **THEN** el formulario conserva los valores actuales de dirección y ciudad sin mostrar error

### Requirement: Mis gimnasios con estado
El frontend SHALL mostrar los gimnasios creados por el usuario autenticado indicando su estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`). La vista SHALL filtrar por un término de búsqueda sobre nombre o dirección y por ciudad, y SHALL paginar el listado en servidor con 8 registros por página.

#### Scenario: Ver mis gimnasios
- **WHEN** un usuario autenticado abre la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios que creó, cada uno con su estado visible

#### Scenario: Mis gimnasios vacío
- **WHEN** un usuario autenticado que no ha creado ningún gimnasio abre la vista de sus gimnasios
- **THEN** el frontend muestra un estado vacío sin errores

#### Scenario: Fallo al cargar mis gimnasios
- **WHEN** la petición de gimnasios del usuario falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios

#### Scenario: Buscar mis gimnasios por nombre o dirección
- **WHEN** el usuario escribe un término de búsqueda en la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios propios cuyo nombre o dirección coinciden con el término

#### Scenario: Filtrar mis gimnasios por ciudad
- **WHEN** el usuario selecciona una ciudad en la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios propios de esa ciudad

#### Scenario: Combinar búsqueda y ciudad en mis gimnasios
- **WHEN** el usuario aplica simultáneamente un término de búsqueda y una ciudad
- **THEN** el frontend muestra únicamente los gimnasios propios que cumplen ambos criterios

#### Scenario: Cambio de filtro reinicia la paginación
- **WHEN** el usuario cambia el término de búsqueda o la ciudad estando en una página posterior a la primera
- **THEN** la vista vuelve a la primera página antes de mostrar los nuevos resultados

#### Scenario: Paginador de mis gimnasios
- **WHEN** el usuario tiene más de 8 gimnasios propios
- **THEN** el frontend muestra 8 gimnasios por página y permite navegar entre páginas conservando los filtros activos

#### Scenario: Fallo al cargar las ciudades de mis gimnasios
- **WHEN** la petición de ciudades de los propios gimnasios falla
- **THEN** el frontend muestra un aviso de error de ciudades sin impedir el resto de la vista

### Requirement: Panel de administración de gimnasios
El frontend SHALL ofrecer, solo a usuarios con rol `admin`, un panel para listar todos los gimnasios filtrando por estado, aprobarlos, inactivarlos o reactivarlos, y editar sus campos. El panel SHALL filtrar además por ciudad y por un término de búsqueda sobre nombre o dirección, y SHALL paginar el listado en servidor con 8 registros por página.

#### Scenario: Admin lista gimnasios por estado
- **WHEN** un usuario con rol `admin` abre el panel y filtra por estado `PENDIENTE`
- **THEN** el frontend muestra únicamente los gimnasios `PENDIENTE`

#### Scenario: Admin aprueba un gimnasio
- **WHEN** un usuario con rol `admin` aprueba un gimnasio `PENDIENTE` desde el panel
- **THEN** el gimnasio queda `ACTIVO` y el panel refleja el nuevo estado

#### Scenario: Admin inactiva y reactiva un gimnasio
- **WHEN** un usuario con rol `admin` inactiva un gimnasio `ACTIVO` y luego lo reactiva
- **THEN** el panel refleja cada cambio de estado (`INACTIVO` y de nuevo `ACTIVO`)

#### Scenario: Admin edita los campos de un gimnasio
- **WHEN** un usuario con rol `admin` edita nombre, dirección, ciudad o coordenadas de un gimnasio desde el panel
- **THEN** el frontend guarda los cambios y el gimnasio conserva su estado

#### Scenario: El formulario de edición precarga el gimnasio por id
- **WHEN** un usuario con rol `admin` abre el formulario de edición de un gimnasio (`?edit=<id>`), esté el gimnasio en el estado que esté y aunque no aparezca en la primera página del listado
- **THEN** el frontend consulta el gimnasio por su id vía de administración y precarga nombre, dirección, ciudad y coordenadas en el formulario

#### Scenario: Usuario sin rol admin no accede al panel
- **WHEN** un usuario autenticado sin rol `admin` intenta abrir el panel de administración
- **THEN** el frontend no muestra el panel y lo redirige fuera de la ruta de administración

#### Scenario: Fallo al cargar la lista del panel
- **WHEN** la petición de gimnasios del panel falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios con el filtro aplicado

#### Scenario: Admin busca por nombre o dirección
- **WHEN** un usuario con rol `admin` escribe un término de búsqueda en el panel
- **THEN** el frontend consulta el backend con ese término y muestra únicamente los gimnasios cuyo nombre o dirección lo contienen, sin distinguir mayúsculas

#### Scenario: Admin filtra por ciudad
- **WHEN** un usuario con rol `admin` elige una ciudad en el selector del panel
- **THEN** el frontend consulta el backend con esa ciudad y muestra únicamente los gimnasios de esa ciudad

#### Scenario: Admin combina búsqueda, ciudad y estado
- **WHEN** un usuario con rol `admin` aplica simultáneamente búsqueda, ciudad y estado
- **THEN** el frontend muestra únicamente los gimnasios que cumplen los tres filtros a la vez

#### Scenario: Cambio de filtro reinicia la paginación
- **WHEN** un usuario con rol `admin` cambia la búsqueda, la ciudad o el estado desde una página distinta de la primera
- **THEN** el panel vuelve a la página 0 y muestra los resultados del primer bloque con los filtros aplicados

#### Scenario: Paginador del panel
- **WHEN** el listado admin tiene más de una página
- **THEN** el panel muestra un paginador y permite navegar entre páginas conservando los filtros activos

#### Scenario: Fallo al cargar las ciudades del panel
- **WHEN** la petición de ciudades del panel admin falla
- **THEN** el frontend informa del error en lugar de mostrar un selector de ciudad vacío sin aviso

### Requirement: Identidad y rol del usuario en el frontend
El frontend SHALL conocer la identidad y los roles del usuario autenticado para mostrar solo las acciones que le corresponden.

#### Scenario: Usuario admin ve acciones de administración
- **WHEN** un usuario autenticado con rol `admin` navega la aplicación
- **THEN** el frontend muestra la entrada al panel de administración

#### Scenario: Usuario común no ve acciones de administración
- **WHEN** un usuario autenticado sin rol `admin` navega la aplicación
- **THEN** el frontend no muestra la entrada al panel de administración

#### Scenario: Usuario sin sesión no ve acciones de creación
- **WHEN** un visitante sin sesión autenticada abre la aplicación
- **THEN** el frontend no muestra acciones de creación ni de administración

### Requirement: Mapa de cercanía en el listado de gimnasios
Con el filtro «Cerca de mí» activo, la pantalla de lista de gimnasios SHALL mostrar
un mapa con la ubicación del usuario y los gimnasios de la página actual, con la
ubicación del usuario diferenciada visualmente de los gimnasios. El mapa SHALL
mostrarse abierto por defecto y SHALL poder ocultarse y volver a mostrarse con un
toggle, sin desactivar el filtro de cercanía.

#### Scenario: Mostrar el mapa al activar el filtro de cercanía
- **WHEN** el usuario activa «Cerca de mí» y concede el permiso de ubicación
- **THEN** la pantalla muestra el mapa con la ubicación del usuario y los gimnasios
  de la página actual, con el mapa visible

#### Scenario: Ubicación del usuario diferenciada
- **WHEN** el mapa está visible con el filtro de cercanía activo
- **THEN** la ubicación del usuario se muestra con un marcador visualmente
  diferenciado de los marcadores de los gimnasios

#### Scenario: Ocultar y mostrar el mapa con el toggle
- **WHEN** el usuario oculta el mapa con el toggle y luego lo muestra de nuevo
- **THEN** el mapa se oculta y se vuelve a mostrar sin desactivar el filtro de
  cercanía ni cambiar la lista de gimnasios

#### Scenario: El toggle solo existe con el filtro activo
- **WHEN** el filtro «Cerca de mí» no está activo
- **THEN** la pantalla no muestra el mapa ni el toggle para ocultarlo

#### Scenario: Desactivar el filtro oculta el mapa
- **WHEN** el usuario desactiva «Cerca de mí» con el filtro y el mapa activos
- **THEN** el mapa y su toggle desaparecen y el listado vuelve al estado sin
  filtro de distancia

### Requirement: Nombre del gimnasio al hacer clic en su marcador
En el mapa de cercanía, al hacer clic en el marcador de un gimnasio SHALL
mostrarse el nombre de ese gimnasio. Los marcadores SHALL ser enfocables con
teclado y accionables con Enter o Espacio para mostrar el mismo nombre.

#### Scenario: Clic en un marcador de gimnasio
- **WHEN** el usuario hace clic en el marcador de un gimnasio en el mapa
- **THEN** se muestra el nombre del gimnasio marcado

#### Scenario: Nombre del gimnasio desde el teclado
- **WHEN** el usuario enfoca el marcador de un gimnasio con el teclado y lo activa con Enter o Espacio
- **THEN** se muestra el nombre del gimnasio marcado

#### Scenario: El mapa refleja la página actual
- **WHEN** el usuario pagina o cambia el radio con el filtro de cercanía activo
- **THEN** el mapa muestra los gimnasios de la página resultante, sin marcadores
  de gimnasios de páginas anteriores

#### Scenario: Sin resultados dentro del radio
- **WHEN** el filtro de cercanía está activo y la página no contiene gimnasios
- **THEN** el mapa, si está visible, muestra únicamente la ubicación del usuario

### Requirement: Liberar el mapa de cercanía al salir de la lista de gimnasios
El mapa de cercanía SHALL liberar sus recursos al destruirse y no SHALL
inicializarse si la destrucción ocurre mientras el mapa aún se está cargando.

#### Scenario: Desactivar el filtro de cercanía con el mapa ya cargado
- **WHEN** el usuario desactiva «Cerca de mí» con el mapa de cercanía ya inicializado
- **THEN** el mapa y sus marcadores se liberan y no queda ningún mapa activo

#### Scenario: Desactivar el filtro mientras el mapa de cercanía se carga
- **WHEN** el usuario desactiva «Cerca de mí» antes de que el mapa de cercanía termine de cargarse
- **THEN** no se inicializa ningún mapa sobre el contenedor abandonado

### Requirement: Limpieza al destruir de las peticiones de la lista de raids

El sistema SHALL cancelar las peticiones de confirmación y de borrado en vuelo
cuando el usuario abandona la lista de raids antes de que se resuelvan, sin
actualizar el store ni mostrar notificaciones después de la destrucción del
componente.

#### Scenario: Confirmación en vuelo al abandonar la lista

- **WHEN** el usuario confirma o quita la asistencia de una raid y navega a otra
  pantalla antes de que el servidor responda
- **THEN** el sistema descarta la respuesta sin actualizar la lista ni mostrar
  ninguna notificación después de la destrucción del componente

#### Scenario: Borrado en vuelo al abandonar la lista

- **WHEN** el usuario elimina una raid y navega a otra pantalla antes de que el
  servidor responda
- **THEN** el sistema descarta la respuesta sin restaurar ni actualizar la lista
  ni mostrar ninguna notificación después de la destrucción del componente

### Requirement: Protección del borrado contra el doble clic

El sistema SHALL ignorar los clics adicionales sobre el control de eliminar
mientras un borrado de esa raid ya está en vuelo, de modo que se envíe una sola
petición de borrado por raid.

#### Scenario: Doble clic sobre el control de eliminar

- **WHEN** el usuario hace clic dos veces sobre el control de eliminar de una
  raid antes de que el servidor responda
- **THEN** el sistema envía una única petición de borrado y muestra como máximo
  una notificación de resultado

### Requirement: Iconos de marcador de Leaflet autohospedados

Las imágenes de los marcadores de los mapas Leaflet SHALL servirse desde el propio despliegue de la aplicación, sin depender de CDN externos en runtime. Los marcadores SHALL conservar su apariencia actual (pin estándar con sombra).

#### Scenario: Marcadores sin acceso a dominios externos

- **WHEN** la aplicación muestra un mapa con marcadores en un entorno sin acceso a dominios externos
- **THEN** los marcadores se renderizan correctamente desde las imágenes servidas por el propio despliegue

#### Scenario: Sin peticiones a CDN para los marcadores

- **WHEN** se carga cualquier mapa de la aplicación
- **THEN** no se realiza ninguna petición a dominios de terceros para las imágenes de los marcadores

### Requirement: Uso de `effect()` limitado a side-effects y excepciones documentadas
El frontend SHALL derivar el estado con `computed`/`linkedSignal` y SHALL reservar `effect()` para side-effects que no pueden expresarse como derivación. Solo son excepciones aceptadas: emitir un `output()` cuando un recurso async (`httpResource`) resuelve o falla; escribir un `FormGroup` imperativo (`patchValue`) desde una señal; y sincronizar `httpResource → store` cuando el store admite además mutaciones imperativas (eventos SSE, actualizaciones optimistas con rollback, restauración de cache) que una derivación sobrescribiría. Cada sitio que use `effect()` por alguna de estas excepciones SHALL dejarlo constancia en un comentario que lo vincule a esta regla.

#### Scenario: Derivación preferida sobre `effect()`
- **WHEN** un valor puede calcularse a partir de señales sin tocar APIs imperativas
- **THEN** se expresa como `computed`/`linkedSignal` y no se usa `effect()`

#### Scenario: Emisión de detalle resuelto
- **WHEN** un componente hijo resuelve el detalle de un recurso async tras una selección del usuario
- **THEN** el detalle (o `null` si falla) se emite al padre con un `effect()` documentado como excepción

#### Scenario: Relleno de formulario desde una señal
- **WHEN** un recurso async aporta los datos de un gimnasio en edición
- **THEN** el `FormGroup` se rellena con `patchValue` desde un `effect()` documentado como excepción

#### Scenario: Store con mutaciones imperativas
- **WHEN** un store recibe respuestas de `httpResource` y además mutaciones imperativas de SSE, optimistas o de restauración de cache
- **THEN** la sincronización desde el recurso se hace con un `effect()` documentado como excepción, sin reemplazar el store por una derivación

#### Scenario: Nuevo uso de `effect()` sin encaje
- **WHEN** un `effect()` no encaja en ninguna de las excepciones anteriores
- **THEN** se refactoriza a derivación reactiva o se justifica y documenta antes de aceptarlo

### Requirement: Marca del header como enlace enfocable
La marca de la aplicación en el header SHALL ser un enlace enfocable que
navegue a la pantalla de inicio, activable con teclado (Enter o Espacio) y
con etiqueta accesible que identifique la aplicación.

#### Scenario: Navegar al inicio desde la marca con teclado
- **WHEN** un usuario enfoca la marca del header y pulsa Enter o Espacio
- **THEN** la app navega a la pantalla de inicio

#### Scenario: Marca identificable para asistencias técnicas
- **WHEN** un lector de pantalla recorre el header
- **THEN** la marca se anuncia como enlace de la aplicación con destino al inicio

### Requirement: Foco visible en controles propios
Los controles propios de la interfaz (botón "Seleccionar" de la tarjeta de
gimnasio, botón de copiar coordenadas y marca del header) SHALL mostrar un
indicador de foco visible cuando reciben el foco por teclado, distinto del
estado de hover.

#### Scenario: Foco por teclado en un control propio
- **WHEN** el usuario navega con el teclado y enfoca un control propio
- **THEN** el control muestra un contorno o resaltado de foco visible sobre la superficie de la tarjeta o del header

### Requirement: Respeto de prefers-reduced-motion
La aplicación SHALL desactivar o minimizar las transiciones y animaciones
(elevaciones, desplazamientos y pulsaciones de tarjetas y botones) cuando el
sistema operativo indica preferencia por movimiento reducido.

#### Scenario: Movimiento reducido activo
- **WHEN** el sistema operativo tiene activado `prefers-reduced-motion: reduce`
- **THEN** las transiciones de hover y de pulsación de tarjetas y botones se desactivan o se reducen a cambios instantáneos, sin afectar a la funcionalidad

### Requirement: Submenú de gimnasios en el header
El header SHALL agrupar las acciones de gimnasios de autenticados — «Crear
gimnasio» y «Mis gimnasios» — en un único submenú desplegable abierto desde
un disparador de icono, en lugar de botones sueltos. El submenú SHALL
desplegarse solo cuando el usuario tiene sesión y SHALL llevar a las mismas
rutas que hoy: creación de gimnasio y listado de los gimnasios del usuario.
Un visitante sin sesión SHALL no ver el disparador ni el submenú.

#### Scenario: Abrir el submenú de gimnasios
- **WHEN** un usuario autenticado pulsa el disparador de gimnasios del header
- **THEN** se despliega un menú con las opciones «Crear gimnasio» y «Mis gimnasios»

#### Scenario: Crear gimnasio desde el submenú
- **WHEN** un usuario autenticado elige «Crear gimnasio» en el submenú de gimnasios
- **THEN** la app navega a la pantalla de creación de gimnasio

#### Scenario: Mis gimnasios desde el submenú
- **WHEN** un usuario autenticado elige «Mis gimnasios» en el submenú de gimnasios
- **THEN** la app navega a la pantalla de sus gimnasios

#### Scenario: Sin sesión no hay submenú de gimnasios
- **WHEN** un visitante sin sesión autenticada navega la aplicación
- **THEN** el header no muestra el disparador de gimnasios ni sus opciones

### Requirement: Raids convocadas junto a Inicio en el header
El header SHALL colocar la acción «Raids convocadas» inmediatamente junto a
la acción «Inicio», como parte de la navegación principal de primer nivel,
disponible desde cualquier pantalla.

#### Scenario: Raids convocadas junto a Inicio
- **WHEN** un usuario navega por la aplicación
- **THEN** el header muestra «Raids convocadas» junto a «Inicio», antes de las acciones de gimnasios, administración y tema

#### Scenario: Navegar a raids desde el header
- **WHEN** un usuario pulsa «Raids convocadas» en el header
- **THEN** la app navega a la pantalla de raids

### Requirement: Avatar de usuario con submenú de perfil y cierre de sesión
El header SHALL mostrar, al final de la barra, un avatar circular con la
primera letra en mayúscula del nombre de usuario de la sesión. El avatar
SHALL abrir un submenú con «Actualizar perfil» y, debajo, «Cerrar sesión»:
la primera navega a `/perfil` y la segunda conserva el cierre de sesión
actual (endpoint de logout del backend). Sin sesión SHALL no haber avatar
ni submenú, y SHALL no quedar botón de cierre de sesión suelto.

#### Scenario: Avatar con la inicial del usuario
- **WHEN** un usuario autenticado navega la aplicación
- **THEN** el header muestra al final un círculo con la primera letra en mayúscula de su nombre de usuario

#### Scenario: Abrir el submenú del avatar
- **WHEN** un usuario autenticado pulsa su avatar
- **THEN** se despliega un menú con «Actualizar perfil» y, debajo, «Cerrar sesión»

#### Scenario: Actualizar el perfil desde el avatar
- **WHEN** un usuario autenticado elige «Actualizar perfil» en el submenú del avatar
- **THEN** la app navega a la pantalla `/perfil`

#### Scenario: Cerrar sesión desde el submenú del avatar
- **WHEN** un usuario autenticado elige «Cerrar sesión» en el submenú del avatar
- **THEN** la app llama al endpoint de logout del backend

#### Scenario: Sin sesión no hay avatar
- **WHEN** un visitante sin sesión autenticada navega la aplicación
- **THEN** el header no muestra avatar ni submenú de usuario

### Requirement: Ruta pública de detalle de raid
La SPA SHALL exponer una ruta de detalle por id accesible sin sesión y sin enlace en el navbar, que carga la raid desde el endpoint público de detalle.

#### Scenario: Visitante sin sesión abre la vista de una raid
- **WHEN** un visitante sin sesión navega a la ruta pública de detalle de una raid activa
- **THEN** la vista se muestra sin redirección al login y sin que la ruta aparezca en el navbar

#### Scenario: Vista pública de una raid inexistente o inactiva
- **WHEN** un visitante abre la ruta pública de detalle de una raid inexistente o ya inactiva
- **THEN** la vista muestra un estado de no encontrada en vez de la card

### Requirement: Vista pública sin acciones de sesión
La vista pública SHALL reutilizar el diseño de la card de raid sin las acciones que requieren sesión: no muestra confirmar asistencia ni eliminar; conserva copiar formato y compartir.

#### Scenario: Card en modo público
- **WHEN** un visitante sin sesión ve la card de una raid en la vista pública
- **THEN** la card no muestra los botones de confirmar ni de eliminar, y muestra los de copiar y compartir

### Requirement: Mapa del gimnasio debajo de la card pública
La vista pública SHALL mostrar el mapa del gimnasio de la raid en línea, debajo de la card, centrado en las coordenadas del gimnasio.

#### Scenario: Mapa visible en la vista pública
- **WHEN** un visitante abre la vista pública de una raid activa
- **THEN** debajo de la card se muestra el mapa del gimnasio de la raid

### Requirement: Botón Compartir junto a copiar
La card de raid SHALL incluir un botón Compartir al lado del botón de copiar formato que comparte la URL pública de la raid (`/r/{id}`), usando la Web Share API cuando esté disponible y copiando la URL al portapapeles como alternativa.

#### Scenario: Compartir desde la card del listado
- **WHEN** el usuario pulsa Compartir en la card de una raid creada
- **THEN** se comparte o se copia la URL pública `/r/{id}` de esa raid

#### Scenario: Compartir sin Web Share API
- **WHEN** el usuario pulsa Compartir en un navegador sin Web Share API
- **THEN** la URL pública `/r/{id}` se copia al portapapeles y se informa al usuario

### Requirement: La vista pública no redirige a login por el stream
La vista pública SHALL no redirigir a login por fallos del stream de tiempo real cuando el visitante no tiene sesión.

#### Scenario: Visitante anónimo en la vista pública
- **WHEN** un visitante sin sesión permanece en la vista pública y el stream no está disponible por falta de sesión
- **THEN** la vista permanece visible sin redirección al login
