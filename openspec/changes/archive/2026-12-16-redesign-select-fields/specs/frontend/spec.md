# Delta Spec: frontend

## ADDED Requirements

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