# Proposal

## Why

La tarjeta de raid del listado muestra el conteo de confirmados como texto (`2 confirmados`) y el botón de confirmación como botón ancho con texto, ocupando espacio que la tarjeta no necesita. Los badges de shiny y de clima potenciado también muestran texto completo junto al jefe, y no existe forma de compartir desde la lista el texto formateado para redes sociales que ya se genera en el formulario. Este cambio densifica la tarjeta: la asistencia se lee como progreso visual y el texto para redes se copia directamente desde la lista.

## What Changes

- El conteo de confirmados se reemplaza por una barra de progreso de ancho completo en la tarjeta, con máximo 20 (constante), icono `group` a la izquierda y color de relleno del primer tipo del jefe; el valor numérico se expone solo a asistencias técnicas.
- La fila inferior se reorganiza en dos filas: hora + botones de copiar/eliminar (solo icono) arriba, y la fila de progreso con el botón de confirmar (solo icono, texto como tooltip + `aria-label`) abajo.
- Los badges pasan a mostrar solo icono/símbolo: shiny solo `✨`, clima solo el icono de clima, y oscuro con el texto reducido a `Osc`. Los textos completos quedan como tooltip + `aria-label`.
- Se agrega un botón de copiar (solo icono) que copia al portapapeles el texto formateado para redes sociales reutilizando el formato del formulario, sin línea de Mapa.
- No hay cambios de API ni de backend; el comportamiento de confirmar/quitar asistencia y de abrir el modal de mapa se mantiene.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio ajusta el comportamiento visible de una capacidad existente. -->

### Modified Capabilities

- `frontend`: se modifica la presentación de la tarjeta de raid — barra de progreso de confirmados, badges sin texto visible, botón de confirmar solo icono y nuevo botón de copiar el texto formateado para redes sociales.

## Impact

- Frontend: `frontend/src/app/features/raids/raid-card/raid-card.component.ts` (y sus tests en `raid-card.component.spec.ts`); reutiliza `FormatService` de `raid-form` y el patrón de portapapeles de `gym-card`.
- Sin cambios en backend, API REST, modelos de datos ni dependencias nuevas.
