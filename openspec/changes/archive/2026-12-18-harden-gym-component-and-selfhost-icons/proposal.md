# Proposal

## Why

Del informe de revisión consolidado (`revisiones/2026-12-16-informe-revision-consolidado.md`, sección "Hallazgos importantes → Frontend") quedan pendientes los puntos 12 y 13: `GymComponent` tiene tres huecos de robustez menores (el estado `publishing` no se resetea si la navegación posterior falla, los errores de carga del catálogo de niveles se tragan en silencio y el campo de hora no valida el formato `HH:MM` más allá del input nativo `type="time"`), y los iconos Material todavía se cargan desde el CDN de Google Fonts (`index.html:10`): dependencia externa en runtime, render-blocking, sin SRI y sobre una fuente de ligaduras deprecada, cuando el proyecto ya autohospeda la fuente Inter con `@fontsource`. El punto 11 (tipo de `GymsService.getGym`) ya fue resuelto por el cambio archivado `2026-12-18-migrate-async-state-to-resource`.

## What Changes

- **`GymComponent.publish()`**: resetear la señal `publishing` al terminar la petición (éxito o error) con `finalize`, de modo que el botón "Publicar raid" no quede bloqueado permanentemente si la navegación a `/raids` fallara.
- **Catálogo de niveles**: informar al usuario cuando la carga del catálogo falla. Hoy `levelsResource = httpResource(...)` deja la lista vacía sin avisar ante error (el propio comentario del código lo reconoce); se debe mostrar un feedback visible (mensaje/snack-bar) usando `levelsResource.error()`.
- **Campo de hora (`timeControl`)**: añadir `Validators.pattern(/^\d{2}:\d{2}$/)` como respaldo del `type="time"` nativo (navegadores sin soporte o valores inyectados), y hacer el parseo en `publish()` robusto para no convertir calladamente un valor inválido en `00:00`.
- **Autohospedar los iconos Material**: añadir la dependencia `@fontsource/material-symbols-outlined`, configurar la fuente de `<mat-icon>` con ella (los nombres de ligadura son compatibles con los actuales) y eliminar el `<link>` a `fonts.googleapis.com` de `index.html`, siguiendo el mismo patrón ya usado para `@fontsource/inter` en `angular.json`.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`:
  - **Publicar la raid desde el formulario**: el botón debe volver a su estado normal al terminar la petición (éxito o error), navegando solo si la publicación tuvo éxito; no debe quedar bloqueado indefinidamente.
  - **Formulario de la raid**: el campo de hora debe validarse con formato `HH:MM` (valor inválido impide generar/publicar y muestra error junto al campo); si la carga del catálogo de niveles falla, la app debe informar al usuario en lugar de mostrar una lista vacía sin aviso.
  - **Nuevo requisito** (ADDED) dentro de `frontend`: los iconos de la interfaz deben servirse desde el propio bundle de la aplicación (fuente autohospedada), sin dependencias externas en runtime.

## Impact

- `frontend/src/app/component/gym/gym.component.ts` (+ `gym.component.html` y `gym.component.spec.ts`): reset de `publishing`, feedback de error de niveles, validor de hora y parseo robusto.
- `frontend/index.html`: eliminación del `<link>` a Google Fonts.
- `frontend/angular.json` y `frontend/package.json` / `pnpm-lock.yaml`: nueva dependencia `@fontsource/material-symbols-outlined` incluida en `styles` (misma lista que `@fontsource/inter`).
- `frontend/src/styles/theme.scss` o `src/styles.css`: ajuste de la familia tipográfica de `<mat-icon>` a Material Symbols Outlined.
- Sin cambios de backend ni de API. Verificación: `pnpm build`, `pnpm lint` y `pnpm test` en verde.