# Proposal: redesign-select-fields

## Why

El formulario de raid quedó con todos los campos de texto en el lenguaje visual unificado (outline, 49px, label flotante sobre el borde, borde/radio/hover del tema), pero los dos `mat-select` (Nivel y Color del gimnasio) siguen en apariencia legacy con subrayado, y el panel desplegable solo tiene fondo y radio heredados. Esto deja al formulario visualmente inconsistente.

## What Changes

- Los dos `mat-form-field` que envuelven `mat-select` (Nivel, Color del gimnasio) pasan a `appearance="outline"`, recibiendo el mismo tratamiento que los inputs: altura de 49px, label flotante sobre el borde, borde 1px y radio del tema, estados hover/focus.
- El panel desplegable del select (`mat-mdc-select-panel`, que comparte regla con el autocomplete) se temea con el lenguaje fractal: superficie `--rp-bg-2`, borde de 1px del tema y sombra de elevación coherente.
- Las opciones del panel adoptan el tema: hover con `--rp-surface-strong` y opción seleccionada con el acento, en tema oscuro y claro.
- Sin cambios de backend ni de comportamiento del formulario (los controles reactivos y sus validaciones quedan intactos).

## Capabilities

### Modified Capabilities

- `frontend`: nuevo requirement que spec'ea los selects y su panel desplegable con el lenguaje visual unificado.

### New Capabilities

(ninguna)

## Impact

- Frontend: `frontend/src/app/component/gym/gym.component.ts` (atributo `appearance` en dos form fields) y `frontend/src/styles/theme-fractal.scss` (reglas del panel y opciones).