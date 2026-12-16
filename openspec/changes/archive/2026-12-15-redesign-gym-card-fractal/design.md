# Design

## Context

La app ya comparte el lenguaje visual fractal (change archivado `ui-redesign-dark-hybrid`): tokens `--rp-*` en `styles/theme-fractal.scss`, paletas dark y light derivada, superficies semitransparentes y radios 6/10/20px. Las tarjetas de gimnasio (`gyms.component.ts`) siguen la estructura previa: bloque de información (nombre, dirección, ciudad, coordenadas) + dos botones apilados ("Seleccionar" stroked y "Copiar coords" texto) + barra de acento a la izquierda.

Referencia elegida (variante B, confirmada por el usuario): la card completa de extensión de Raycast, nodo Figma `3003:974` — ícono 32px + título semibold arriba, botón de acción a la derecha (superficie `#ffffff1a`, radio 6px), descripción apagada debajo y fila de métricas con íconos (autor, comandos, instalaciones).

## Goals / Non-Goals

**Goals:**

- Alinear la tarjeta de gimnasio al layout de la card completa (variante B) usando los tokens existentes.
- Preservar todas las interacciones de la spec `frontend` (selección, copiar coordenadas, acento de equipo, hover/click feedback).

**Non-Goals:**

- No se cambia comportamiento, rutas, servicios ni backend.
- No se rediseñan otras superficies (header, formulario) ya cubiertas por `ui-redesign-dark-hybrid`.
- No se introducen dependencias ni nuevas paletas.

## Decisions

- **D1 — Layout de la variante B**: fila 1 = ícono 32px + título semibold + botón "Seleccionar"; fila 2 = dirección como descripción; fila 3 = métricas (ciudad con marcador, coordenadas con icono de pin, botón pill "Copiar coords" a la derecha). Alternativa considered: card compacta (nodos `3003:815`/`3003:956`) sin botón de selección — descartada por preferencia explícita del usuario.
- **D2 — Mapeo de datos**: nombre→título, dirección→descripción, ciudad+coordenadas→fila de métricas, acento de color del equipo→ícono (satisface el requisito de acento discreto y llena el hueco del ícono del diseño). El modelo `Gym` no expone color de equipo, así que el ícono mantiene el acento neutral del tema (como hoy).
- **D3 — Botón "Seleccionar" explícito**: se conserva como acción principal (superficie fuerte `--rp-surface-strong`, radio 6px, como el "Install" del diseño); el click en la tarjeta también sigue seleccionando (comportamiento existente).
- **D4 — Copiar coordenadas como botón pill**: la spec `frontend` exige un "botón de copiar coordenadas"; se mantiene como botón pill discreto al final de la fila de métricas.
- **D5 — Tokens, no colores fijos**: superficies, bordes, radios y textos usan `--rp-surface`, `--rp-surface-strong`, `--rp-outline`, `--rp-radius-*`, `--rp-text*`; así la tarjeta funciona en dark y en el claro derivado sin reglas duplicadas.
- **D6 — Feedback conservado**: hover (elevación + desplazamiento) y pulsación (`:active` / ripple existente) se mantienen sobre la nueva estructura.

## Risks / Trade-offs

- [La card más alta reduce densidad de la grilla] → aceptable: la grilla es de 1–2 columnas y las métricas añaden valor visual; verificar en capturas.
- [Texto de métricas apagado puede perder contraste en light] → usar `--rp-text-muted` (alfas derivados ya validados) y revisar en la verificación visual.
- [Duplicación de acciones (click en card + botón)] → intencional: el botón da affordance explícita; el click queda como atajo existente.

## Migration Plan

Cambio solo de frontend; despliegue con el flujo existente. Rollback: revert del commit de `gyms.component.ts`.