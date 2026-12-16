# Tasks

## 1. Corrección del label flotante

- [x] 1.1 Reemplazar el atributo inválido `matFormFieldLabel` por `<mat-label>` en `pokemon-search.component.ts`, `gyms.component.ts` y `gym.component.ts`, y verificar en el DOM que el wrapper ya no lleva la clase `mdc-text-field--no-label` y que el label se comporta como label flotante (sin label en línea junto al placeholder)

## 2. Aparición outline y tratamiento visual unificado

- [x] 2.1 Establecer `appearance="outline"` en los campos de texto del formulario (clima, ronda, hora, cantidad confirmados) y en la búsqueda de jefe, y verificar que el label flota sobre el borde superior del campo
- [x] 2.2 Añadir en `frontend/src/styles/theme-fractal.scss` los overrides del tratamiento unificado: `--mat-form-field-container-height: 49px`, transform del label flotado en outline derivado de la variable, borde 1px con opacidad 10%, radio 6px, superficie semitransparente y placeholder al 40%, con sus valores derivados para el tema claro, y verificar en ambos temas que el label queda sobre el borde y el campo mide ~49px

## 3. Barra de búsqueda de gimnasios con atajo

- [x] 3.1 Reajustar el template del buscador en `gyms.component.ts` al patrón del nodo de Figma (sin label flotante, solo placeholder, badge de atajo a la derecha con radios 4px y fondo semitransparente), verificando la presentación en la página inicial
- [x] 3.2 Implementar el atajo Ctrl+K / Cmd+K que enfoca el campo de búsqueda y el badge adaptativo por plataforma (⌘ en macOS, Ctrl en el resto), verificando en el navegador que la combinación enfoca el campo y el badge muestra el símbolo correcto

## 4. Verificación de integración visual

- [x] 4.1 Ejecutar los tests unitarios del frontend (`ng test`) y la compilación (`ng build`), y revisar manualmente los contextos de input (buscador de gimnasios, búsqueda de jefe, formulario de raid) en ambos temas contra el diseño de referencia, confirmando los escenarios del delta de specs

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.