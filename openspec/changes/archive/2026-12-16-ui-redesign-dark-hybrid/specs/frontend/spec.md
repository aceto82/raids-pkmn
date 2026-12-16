# Spec Delta

## ADDED Requirements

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