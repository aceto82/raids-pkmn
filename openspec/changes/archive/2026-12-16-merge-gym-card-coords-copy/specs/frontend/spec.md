# Delta Spec: frontend

## ADDED Requirements

### Requirement: Copiar coordenadas desde la tarjeta de gimnasio
La tarjeta de gimnasio SHALL presentar las coordenadas como el único elemento de copiado de su footer: un botón que muestra las coordenadas con su icono y lleva el tooltip `title="Copiar coordenadas"` y `aria-label="Copiar coordenadas"`. No SHALL existir ningún otro botón de copiado en la tarjeta.

#### Scenario: Copiar al hacer clic en las coordenadas
- **WHEN** un usuario pulsa el elemento de coordenadas de una tarjeta
- **THEN** las coordenadas del gimnasio se copian al portapapeles y se muestra un aviso indicando que fue copiado, sin navegar a la selección del gimnasio

#### Scenario: Tooltip y etiqueta accesible
- **WHEN** un usuario pasa el cursor o enfoca el elemento de coordenadas
- **THEN** el elemento muestra el tooltip "Copiar coordenadas" y expone la misma etiqueta accesible (`aria-label`)