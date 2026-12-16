# Tasks

## 1. Modelo y servicio de formato

- [x] 1.1 En `models/raid-form.ts`: cambiar `weather: string` por `weatherBoosted: boolean` y añadir `bossTypes: string[]` a `RaidFormData`. Verificar: compila (`ng build` o `tsc`) sin errores de tipos.
- [x] 1.2 Crear la constante tipo → icono de clima (tabla D3 del design, claves en inglés) en el frontend. Verificar: constante exportada con los 18 tipos mapeados.
- [x] 1.3 En `FormatService.buildFormat`: eliminar la línea `Clima: ...`. Verificar: test unitario de `buildFormat` con `weatherBoosted: true` que el texto no contiene "Clima:".
- [x] 1.4 En `FormatService.buildBossLine`: añadir ` ⬆️` + iconos de clima derivados de `bossTypes` (máximo dos, deduplicados, solo si `weatherBoosted`). Verificar: tests unitarios — un tipo (fuego → `⬆️☀️`), dos tipos distintos (agua+psíquico → `⬆️🌧️🌬️`), dos tipos mismo clima (fuego+planta → `⬆️☀️`), checkbox inactivo (sin símbolos), y orden con ` oscuro`/`✨`.

## 2. Formulario (gym.component)

- [x] 2.1 Sustituir el input de texto de clima por `<mat-checkbox>` "Clima potenciado" dentro de la card del jefe, junto a los checkboxes "Shiny" y "Oscuro"; `weatherControl` pasa a `FormControl(false)` booleano y se actualiza el ensamblado de `RaidFormData` en `generate()` (incluido `bossTypes`). Verificar: el checkbox aparece en la card del jefe junto a "Shiny" y "Oscuro", desmarcado por defecto; no existe input de clima.
- [x] 2.2 Quitar los emojis de las opciones del `mat-select` de color del gimnasio ("Amarillo", "Azul", "Rojo", "Blanco"). Verificar: las opciones se muestran sin emoji y la línea `Gimnasio:` del formato conserva su emoji.
- [x] 2.3 Capitalizar la primera letra del nombre al seleccionar jefe en `onPokemonSelected` (setear `bossNameControl` con el nombre capitalizado). Verificar: el card y la línea de jefe muestran "Pikachu" en vez de "pikachu".
- [x] 2.4 Añadir acción "Cerrar" al snackbar de copiado (`snackBar.open(..., 'Cerrar', ...)`). Verificar: el aviso muestra el botón y se cierra al pulsarlo.

## 3. Verificación de integración

- [x] 3.1 Ejecutar la suite de tests del frontend (`ng test` / `npm test`) en verde, incluyendo los tests actualizados de `format.service` y `gym.component`.
- [x] 3.2 Prueba manual E2E: seleccionar un jefe de dos tipos, activar clima, generar y comprobar el texto copiado (iconos en la línea de jefe, sin línea Clima, nombre con mayúscula, snackbar cerrable). Pedir al usuario las credenciales de prueba de Keycloak si requiere autenticación.