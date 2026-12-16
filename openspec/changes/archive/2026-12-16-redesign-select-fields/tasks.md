# Tasks: redesign-select-fields

## 1. Campos de selección

- [x] 1.1 En `gym.component.ts`, añadir `appearance="outline"` a los dos `mat-form-field` que envuelven los `mat-select` de Nivel y Color del gimnasio.

## 2. Panel desplegable

- [x] 2.1 En `theme-fractal.scss`, extender el bloque de paneles (`.mat-mdc-select-panel`, `.mat-mdc-autocomplete-panel`): borde de 1px del tema y sombra de elevación coherente, además del fondo y radio actuales.
- [x] 2.2 Temear las opciones del panel: hover con `--rp-surface-strong`, opción seleccionada con el acento del tema y colores de texto del tema, en oscuro y claro.

## 3. Verificación

- [x] 3.1 Ejecutar `ng test` y `ng build`; verificar en navegador (sesión autenticada) que los selects muestran el tratamiento outline de 49px con label flotante y que el panel desplegable refleja el tema en ambos temas.