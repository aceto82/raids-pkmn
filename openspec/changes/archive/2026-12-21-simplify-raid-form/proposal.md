# Proposal

## Why

El formulario de raid tiene dos acciones de salida que compiten: "Generar formato" (genera y copia el texto) y "Publicar raid". La generación/copia ya vive en la vista de raids, en el botón de copiar de cada tarjeta, así que el botón del formulario es duplicado y confunde cuál es la acción principal. Además, el estado vacío de la card del jefe es solo un icono y un texto sueltos, que no se parecen a la card con jefe seleccionado, y el checkbox "URL mapa" solo alimentaba esa generación local.

## What Changes

- Se elimina del formulario de raid el botón "Generar formato" y toda su funcionalidad: el método `generate()`, la señal `generatedText()`, el bloque de texto generado del template y sus estilos, y las dependencias exclusivas de esa vía (`FormatService` y `Clipboard` en el componente). La generación/copia del texto queda únicamente en la vista de raids, en el botón de copiar de la tarjeta (`raid-card`).
- Se elimina el checkbox "URL mapa" del formulario (`mapUrlControl` y su entrada en el `form group`). No se toca `RaidFormData.mapUrl` ni `FormatService`: la tarjeta de raid ya copia con `mapUrl: false`.
- El botón principal pasa a ser único y de tipo primario: "Crear raid" (`mat-flat-button` primary, `type="submit"`), en lugar del "Publicar raid" `mat-stroked-button`. El envío se hace por `(ngSubmit)` del formulario; si el formulario es inválido se marcan todos los campos como tocados para mostrar los errores, y si es válido se crea la raid contra el backend y se navega a `/raids`.
- El placeholder de la card del jefe, cuando aún no se ha elegido ningún Pokémon, pasa a ser un espejo de la card con jefe: zona izquierda con `N°---` y el mensaje "Selecciona un jefe de incursión", y panel lateral neutro de la misma altura con el icono `pest_control` centrado, sin toggles.
- Se actualizan los tests del formulario: se retiran los de `generate()` y de "Generar formato"/"URL mapa", y se cubren el botón "Crear raid", el envío por `ngSubmit` y el placeholder espejo.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio modifica comportamiento existente dentro de la capability `frontend`. -->

### Modified Capabilities

- `frontend`: se eliminan los requisitos de generar el texto desde el formulario y de copiarlo desde ahí, se renombra y se vuelve primario el botón de creación de la raid (antes "Publicar raid"), se retira el checkbox "URL mapa" del formulario y se redefine el estado vacío de la card del jefe como espejo de la card con jefe. La generación/copia desde la tarjeta de la vista de raids se mantiene.

## Impact

- Frontend únicamente; sin cambios de backend ni de API REST.
- Archivos afectados: `frontend/src/app/features/raid-form/raid-form.component.{ts,html,scss}`, `frontend/src/app/features/raid-form/raid-form.component.spec.ts`.
- Sin cambios en `FormatService`, `RaidFormData`, `raid-card` ni en el resto de features: la vista de raids ya expone la generación/copia del texto.
