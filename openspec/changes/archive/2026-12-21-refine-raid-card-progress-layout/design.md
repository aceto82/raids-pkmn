# Design

## Context

La tarjeta de raid (`frontend/src/app/features/raids/raid-card/raid-card.component.ts`) ya tiene la barra de progreso (máximo `MAX_CONFIRMED = 20`, relleno con el color del primer tipo vía `bossTint()`) en la segunda fila del pie, debajo de la fila hora + copiar/eliminar, y el conteo numérico solo en `aria-valuetext`. El icono del gimnasio (`place`) usa `color: var(--rp-accent)`. El color del equipo existe solo como tipo `GymColor` (`'yellow' | 'blue' | 'red' | 'white'`) y como `GYM_COLOR_EMOJI` en `frontend/src/app/features/raid-form/models/raid-form.ts`; no hay mapeo a hex. Ver `proposal.md` para la motivación y la spec delta de `frontend` para el comportamiento requerido.

## Goals / Non-Goals

**Goals:**
- Subir la fila de progreso a la primera posición del pie y mostrar el conteo visible debajo de la barra.
- Pintar el icono del gimnasio con el color del equipo.

**Non-Goals:**
- Cambios de backend, de la API o del modelo `Raid`.
- Cambiar el máximo de la barra, su color de relleno ni el comportamiento de confirmar/copiar/eliminar.

## Decisions

1. **Intercambiar el orden de las dos filas del pie.** La fila de progreso (icono `group` + barra + confirmar) pasa arriba y la fila hora + copiar/eliminar queda debajo. Confirmar permanece a la derecha de la barra, tal como hoy; solo cambia el orden. Alternativa descartada: mover confirmar a la fila de acciones, porque la barra dejaría de tener un botón asociado a su derecha.
2. **Conteo visible como etiqueta bajo el track, en formato `N de 20`.** Reutiliza el `confirmedText()` existente, recortado a `N de 20` para la vista (p. ej. `2 de 20`), y mantiene el texto accesible completo (`N de 20 confirmados`) en `aria-valuetext`/`aria-label`. Alternativa descartada: centrar el texto sobre la barra, porque a porcentajes bajos el texto caería mitad sobre el relleno y mitad sobre el fondo, exigiendo contraste adaptativo.
3. **Mapeo `GYM_COLORS` junto a `GYM_COLOR_EMOJI`.** Nueva constante `Record<GymColor, string>` en `raid-form/models/raid-form.ts` con `yellow: '#FFCB05'`, `blue: '#1E5AA8'`, `red: '#E3350D'` y `white: '#919AA2'` (mismo neutro que el fallback de `POKEMON_TYPE_COLORS`). La card expone un `computed` `gymColorHex()` y lo aplica como `style.color` al icono. Alternativa descartada: blanco literal `#FFFFFF`, invisible sobre superficies claras; y descartado `color-mix` con acento, porque el color debe ser el del equipo, no el tema.

## Risks / Trade-offs

- [El hex amarillo `#FFCB05` puede tener bajo contraste sobre superficies claras] → Mitigación: es el color canónico del equipo; si en revisión visual se ve débil, se evalúa oscurecerlo solo en este mapeo sin tocar `GYM_COLOR_EMOJI`.
- [La etiqueta bajo la barra añade una línea al pie] → Mitigación: la fila de progreso se apila (barra arriba, etiqueta debajo) sin cambiar el ancho total de la tarjeta.

## Migration Plan

Cambio solo de frontend, sin migraciones de datos ni despliegue especial: se despliega con el resto del frontend y se revierte con el commit correspondiente si la revisión visual lo requiere.
