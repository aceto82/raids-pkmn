# Proposal

## Why

El lenguaje visual de la aplicación (tokens `--rp-*`, tipografía Inter, radios 6/10/20px) ya sigue el estilo Raycast, pero los campos de texto (`matInput`) conservan el tratamiento por defecto de Angular Material: outline con opacidad alta y label flotante. El archivo de Figma "Raycast.com → Web Pages UI" (nodo `3003:743`) define el tratamiento de referencia para los inputs: superficie semitransparente white 5%, borde de 1px con opacidad 10%, radio 6px, placeholder white 40% y, para la barra de búsqueda, un patrón sin label con badge de atajo ⌘K. Alinear los inputs con ese diseño unifica la experiencia y hace del atajo de teclado una mejora de usabilidad real.

## What Changes

- **Corrección del registro del label flotante**: los tres componentes usan el atributo `matFormFieldLabel`, que no existe en Material 22 (los selectores válidos son el elemento `<mat-label>` o `label[matFormFieldFloatingLabel]`). Por eso Material marca el campo con `mdc-text-field--no-label` y el label se renderiza en línea junto al placeholder, produciendo un campo de ~90px. Se reemplaza por el label flotante correcto para que Material gestione el float y el notch.
- **Aparición `outline` en todos los campos de texto**, de modo que el label flotante se ubique sobre el borde superior del campo.
- **Altura de referencia 49px** (nodo de Figma) mediante `--mat-form-field-container-height`, más un override del transform del label flotado en outline derivado de la misma variable (`translateY(calc(calc(6.75px + var(--mat-form-field-container-height) / 2) * -1)) scale(0.75)`), ya que el valor fijo de Material (`-34.75px`) está calibrado para 56px y desalinearía el label del borde. Verificado en runtime: con el override, el label queda sobre el borde a cualquier altura.
- Tratamiento visual unificado para **todos** los campos de texto (`matInput`) según el nodo de Figma: borde 1px con opacidad 10% (superficie y placeholder ya coinciden con tokens existentes), radio 6px, placeholder Inter 15px con opacidad 40%. El tratamiento se aplica en ambos temas (claro derivado del oscuro con el mismo patrón de derivación de `theme-fractal.scss`).
- Se **conservan los labels flotantes** en los campos del formulario de la raid (Clima, Ronda, Hora, Cantidad confirmados) y en la búsqueda de jefe de incursión, por usabilidad y accesibilidad.
- La **búsqueda de gimnasios** pasa al patrón exacto del nodo de Figma: sin label flotante, solo placeholder; badge de atajo (⌘ y K, 20×20px, radio 4px, fondo white 10%) a la derecha; y atajo de teclado **real** que enfoca el campo de búsqueda con Ctrl+K / Cmd+K (badge adaptativo por plataforma: ⌘ en macOS, Ctrl en el resto).
- No hay cambios de backend, de API ni de dependencias.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: se añaden requirements sobre el estilo visual unificado de los campos de texto y sobre la barra de búsqueda de gimnasios (patrón Raycast sin label, badge de atajo y focus por teclado). Los requirements existentes de formulario y búsqueda no cambian su comportamiento funcional, solo su presentación y el nuevo atajo.

## Impact

- `frontend/src/styles/theme-fractal.scss`: overrides globales de los componentes internos de Material para el tratamiento visual de los inputs (patrón ya existente en la hoja global).
- `frontend/src/app/component/gyms/gyms.component.ts`: template del buscador (quitar label flotante, añadir placeholder y badge de atajo) y listener de teclado para el shortcut; corrección del label en los campos restantes.
- `frontend/src/app/component/pokemon-search/pokemon-search.component.ts` y `frontend/src/app/component/gym/gym.component.ts`: corrección del label flotante (atributo inválido → `<mat-label>`) y aparición `outline`; heredan el resto del tratamiento visual.
- Sin cambios en backend, APIs, rutas ni credenciales.