# Proposal: merge-gym-card-coords-copy

## Why

La tarjeta de gimnasio muestra las coordenadas y un botón "Copiar coords" como elementos separados, aunque ambos representan la misma acción (copiar las coordenadas del gimnasio). Esta duplicidad añade ruido visual y un elemento clicable redundante en el footer de cada card.

## What Changes

- El `meta-item` de coordenadas de la tarjeta pasa a ser el único botón de copiado: muestra las coordenadas como texto visible con su icono `pin_drop` y lleva `title="Copiar coordenadas"` (tooltip) y `aria-label="Copiar coordenadas"` para accesibilidad.
- Al hacer clic se ejecuta la copia al portapapeles con el aviso (toast) existente, conservando `stopPropagation` para no disparar la selección del gimnasio.
- **BREAKING** (visual, no de API): se elimina el botón de texto "Copiar coords" del footer de la tarjeta.
- Estilo: el botón hereda el aspecto muted del meta actual (color apagado, icono) con hover que aclara el texto y `cursor: pointer`, en ambos temas.

## Capabilities

### Modified Capabilities

- `frontend`: el requirement de la lista de gimnasios se ajusta para spec'ar el comportamiento de copiado desde la card (coordenadas como botón con tooltip "Copiar coordenadas").

### New Capabilities

(ninguna)

## Impact

- Frontend: `frontend/src/app/component/gyms/gyms.component.ts` (template del footer y estilos `.gym-meta`).
- Sin cambios de backend ni de API.