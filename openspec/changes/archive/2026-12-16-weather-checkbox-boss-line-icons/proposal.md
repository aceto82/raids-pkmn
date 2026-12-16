# Proposal

## Why

El campo "Clima" del formulario es hoy un input de texto libre cuyo valor se vuelca en una línea `Clima: ...` del texto generado, lo que no refleja cómo los jugadores de Pokémon GO indican un jefe potenciado por el clima (un marker visual en la convocatoria). Además hay detalles de pulido en el formulario y el texto generado que reducen la coherencia visual: emojis dentro del selector de color del gimnasio (que duplican los del formato), nombres de Pokémon en minúscula en el card y en el texto, y un snackbar de copiado que no se puede cerrar.

## What Changes

- El campo "Clima" pasa de input de texto a **checkbox** "Clima potenciado", ubicado dentro de la card del jefe, junto a los checkboxes "Shiny" y "Oscuro".
- Se **elimina la línea `Clima:`** del texto generado; el clima ya no es una línea del formato.
- La línea de jefe (`buildBossLine`) añade, cuando el checkbox está activo, un indicador de potenciación por clima: flecha hacia arriba `⬆️` seguida del icono de clima derivado del tipo (o tipos) del jefe, con máximo dos iconos de clima (uno por tipo, deduplicados si coinciden).
- Se elimina la línea opcional `Clima: ...` del texto generado en todos los casos.
- El selector "Color del gimnasio" muestra las opciones **sin emojis**; los emojis de color (`GYM_COLOR_EMOJI`) se conservan únicamente en la línea de gimnasio del texto generado.
- El nombre del Pokémon mostrado en el card del jefe y en la línea de jefe del texto generado empieza con **mayúscula inicial**.
- El snackbar "Texto copiado al portapapeles" incluye una **acción para cerrarlo** manualmente.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: cambian requisitos del formulario de la raid (clima como checkbox en vez de texto libre, opciones de color del gimnasio sin emoji), del texto generado (eliminación de la línea de clima, iconos de potenciación por clima en la línea de jefe, nombre del jefe con mayúscula inicial) y del aviso de copiado (snackbar cerrable).

## Impact

- `frontend/src/app/component/gym/gym.component.ts`: checkbox de clima, quitar emojis del `mat-select`, capitalización del nombre al seleccionar jefe, snackbar con acción de cierre.
- `frontend/src/app/models/raid-form.ts`: `weather: string` pasa a ser booleano (p. ej. `weatherBoosted: boolean`); los tipos del jefe pasan a estar disponibles para el formato.
- `frontend/src/app/service/format.service.ts`: `buildBossLine` añade los iconos; `buildFormat` elimina la línea de clima.
- Tests unitarios de `format.service` y del componente gym.
- Sin cambios de backend ni de API.