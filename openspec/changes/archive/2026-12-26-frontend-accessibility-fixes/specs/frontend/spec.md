# Spec Delta

## ADDED Requirements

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

## MODIFIED Requirements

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
- **THEN** el mapa muestra los gimnasios de la página resultante, sin marcadores de gimnasios de páginas anteriores

#### Scenario: Sin resultados dentro del radio
- **WHEN** el filtro de cercanía está activo y la página no contiene gimnasios
- **THEN** el mapa, si está visible, muestra únicamente la ubicación del usuario
