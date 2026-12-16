# Proposal

## Why

Al navegar de la lista de gimnasios al detalle/formulario y volver, el componente `GymsComponent` se destruye y se recreate: el texto del filtro, la página actual, la lista de gimnasios y la posición del scroll se pierden, obligando al usuario a rehacer la búsqueda y la paginación. Esto rompe la sensación de continuidad en un flujo que el usuario repite constantemente (buscar un gym, crear el texto de la raid, volver a buscar otro).

## What Changes

- Introducir un store de estado con NgRx SignalStore (`@ngrx/signals`) que conserva el estado de la última vista del listado de gimnasios: texto del filtro (`search`), página actual (`page`), lista de gimnasios de esa página (`gyms`), total de páginas (`totalPages`) y posición de scroll (`scrollY`).
- Al volver al listado desde el formulario, el componente restaura el estado cacheado **sin re-disparar la petición HTTP** (opción A: restaurar tal cual, sin re-fetch).
- Al restaurar, la posición de scroll se recupera con `window.scrollTo({ top: scrollY, behavior: 'smooth' })` en `afterNextRender`.
- Al cambiar el filtro de búsqueda (que resetea a página 0) o al cambiar de página, el store se actualiza con los datos frescos devueltos por el servidor.
- `loading` y `error` permanecen como señales locales del componente, ya que solo tienen sentido durante un fetch real.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: el requisito "Listar y buscar gimnasios" y/o "Paginación de la lista de gimnasios" se modifican para exigir que el estado del listado (filtro, página, lista de la página, total de páginas y posición de scroll) se conserve entre navegaciones al formulario y se restaure al volver, con scroll suave.

## Impact

- **Dependencia nueva**: `@ngrx/signals` en `frontend/package.json`.
- **Código nuevo**: `frontend/src/app/store/gyms-list.store.ts` (signalStore).
- **Código modificado**: `frontend/src/app/component/gyms/gyms.component.ts` (leer/escribir el store en lugar de señales locales para search, page, gyms, totalPages; guardar scrollY al salir; restauración con scroll suave).
- **Sin cambios de backend**: los endpoints de listado paginado existentes no se modifican.