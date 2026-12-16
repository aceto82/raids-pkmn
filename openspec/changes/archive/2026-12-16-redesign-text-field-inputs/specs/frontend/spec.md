# Spec Delta

## ADDED Requirements

### Requirement: Label flotante sobre el borde a la altura de referencia
El sistema SHALL presentar todos los campos de texto con la apariencia outline y su label flotante registrado como tal por el componente de formulario (no renderizado en línea dentro del campo), ubicado sobre el borde superior del campo con el notch del borde a su alrededor, a una altura de referencia de 49px según el diseño.

#### Scenario: Campos del formulario con label sobre el borde
- **WHEN** el usuario abre el formulario de la raid
- **THEN** cada campo de texto (clima, ronda, hora, cantidad confirmados) muestra su label flotante sobre el borde superior del campo, a ~49px de altura, sin renderizar el label en línea junto al placeholder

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