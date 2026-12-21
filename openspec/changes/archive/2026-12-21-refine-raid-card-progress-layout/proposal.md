# Proposal

## Why

La tarjeta de raid ya muestra la asistencia como barra de progreso, pero la fila de progreso va debajo de la hora y los botones de copiar/eliminar, y el conteo numérico no se ve (solo a asistencias técnicas). Además, el icono del gimnasio usa el acento global de la app en lugar del color del equipo del gimnasio, perdiendo una señal visual que el propio formato para redes ya expresa con emojis. Este cambio sube la barra a la primera fila del pie, hace visible el conteo debajo de la barra y tiñe el icono del gimnasio con el color de su equipo.

## What Changes

- La fila de progreso de confirmados pasa a ser la primera fila del pie de la tarjeta (icono de grupo + barra + botón de confirmar a la derecha); debajo quedan la hora y los botones de copiar/eliminar.
- Debajo de la barra se muestra el conteo visible en formato `N de 20` (sin la palabra "confirmados"); el texto accesible completo se mantiene.
- El icono del gimnasio se pinta con el color del equipo según `gymColor` (amarillo, azul, rojo o neutro para blanco), en lugar del acento global de la app.
- No hay cambios de API ni de backend; confirmar/quitar asistencia, copiar y abrir el modal de mapa se mantienen.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio ajusta la presentación de una capacidad existente. -->

### Modified Capabilities

- `frontend`: se modifica la presentación de la tarjeta de raid — orden de las filas del pie, conteo visible debajo de la barra de progreso y color del icono del gimnasio según el equipo.

## Impact

- Frontend: `frontend/src/app/features/raids/raid-card/raid-card.component.ts` (y sus tests en `raid-card.component.spec.ts`) y el mapeo de colores de gimnasio en `frontend/src/app/features/raid-form/models/raid-form.ts`.
- Sin cambios en backend, API REST, modelos de datos ni dependencias nuevas.
