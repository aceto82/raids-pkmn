# Tasks

## 1. Dependencia y store

- [x] 1.1 Agregar `@ngrx/signals` a `frontend/package.json` e instalar (`npm install` en `frontend/`); verificar que `ng build` compila sin errores.
- [x] 1.2 Crear `frontend/src/app/store/gyms-list.store.ts` con un signalStore que exponga `search`, `page`, `gyms`, `totalPages`, `scrollY` y `hasCache`, más los métodos de actualización (`setSearch`, `setPage`, `setResults`, `setScroll`); verificar con un spec unitario que los patches actualizan el estado y `hasCache`.

## 2. Integración en GymsComponent

- [x] 2.1 Reemplazar las señales locales `search`, `page`, `gyms`, `totalPages` por lecturas/escrituras del store en `GymsComponent`, manteniendo `loading` y `error` como señales locales; verificar que el comportamiento actual (búsqueda con debounce, paginación, reset a página 0 al buscar) sigue igual con los tests existentes del componente.
- [x] 2.2 Al montar, si `hasCache` es verdadero, restaurar el estado desde el store sin llamar al servidor; si no, cargar normalmente; verificar con un spec que la restauración evita la llamada HTTP y pinta la lista/página guardadas.
- [x] 2.3 Guardar `scrollY` al navegar al formulario (al seleccionar un gimnasio o al destruir el componente) y restaurarlo en `afterNextRender` con `window.scrollTo({ top: scrollY, behavior: 'smooth' })`; verificar manualmente que al volver el scroll animado llega a la posición guardada.
- [x] 2.4 Al obtener resultados frescos (búsqueda o cambio de página), actualizar el store con `patchState` (lista, página, total de páginas); en error de fetch, no tocar el estado conservado; verificar con un spec que el estado del store refleja la última respuesta exitosa.

## 3. Verificación de integración

- [x] 3.1 Prueba manual E2E del flujo completo: buscar un término, ir a una página > 0, desplazarse con scroll, seleccionar un gimnasio, volver desde el formulario; confirmar que filtro, página, lista, total de páginas y scroll (con animación suave) se restauran sin nueva petición de listado; preguntar al usuario las credenciales de prueba si la app requiere autenticación.