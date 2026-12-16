# Proposal

## Why

Tras el change `ui-redesign-dark-hybrid`, la app comparte lenguaje visual fractal (superficies semitransparentes, radios, acento violeta), pero las tarjetas de gimnasio conservan la estructura anterior (bloque de info + dos botones apilados). El usuario eligió como referencia la **card completa de extensión de Raycast** (nodo Figma `3003:974`) para alinear cada tarjeta de gimnasio con ese lenguaje: ícono + título con acción explícita, descripción y fila de métricas.

## What Changes

- Re-estructurar la tarjeta de gimnasio en `gyms.component.ts` al layout de la card completa (variante B):
  - Fila 1: ícono 32px (acento de color del equipo / monograma) + título semibold (nombre del gimnasio) + botón "Seleccionar" (superficie fuerte, radio 6px).
  - Fila 2: dirección como descripción apagada.
  - Fila 3: métricas — ciudad con marcador, coordenadas con icono de pin, y botón pill "Copiar coords".
- Conservar interacciones existentes: click en la tarjeta selecciona, botón de copiar coordenadas, retroalimentación hover/click y acento de color del equipo.
- Funcionar en ambos temas vía los tokens `--rp-*` existentes (dark y claro derivado).
- Sin cambios de comportamiento, API ni rutas: no hay delta de specs (`skip_specs: true`).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

(ninguna: los requisitos de `frontend` —listar/buscar, seleccionar, copiar coordenadas, acento de equipo, retroalimentación— no cambian; solo la estructura visual interna de la tarjeta.)

## Impact

- **Frontend**: `frontend/src/app/component/gyms/gyms.component.ts` (template y styles de la tarjeta). Los tokens y overrides viven ya en `styles/theme-fractal.scss`; no se esperan cambios ahí salvo ajustes menores de espaciado.
- **Backend**: sin cambios.
- **Dependencias**: sin nuevas librerías.