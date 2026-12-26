# Tasks

## 1. Auto-hospedado de los iconos de Leaflet

- [x] 1.1 Añadir en `frontend/angular.json` una entrada de `assets` que copie `marker-icon.png` y `marker-shadow.png` desde `node_modules/leaflet/dist/images/` a la salida `leaflet/` (restringiendo el glob a esos dos nombres si es posible; si se usa `marker-*.png`, documentar en el código que el `-2x` queda sin uso). Verificar: `pnpm build` genera `dist/.../leaflet/marker-icon.png` y `dist/.../leaflet/marker-shadow.png`.
- [x] 1.2 Cambiar en `frontend/src/app/shared/utils/leaflet.ts` las constantes `MARKER_ICON_URL` y `MARKER_SHADOW_URL` a las rutas locales `/leaflet/marker-icon.png` y `/leaflet/marker-shadow.png`, y actualizar los comentarios que mencionan el CDN. Verificar: `grep -rn unpkg frontend/src` no devuelve resultados.
- [x] 1.3 Añadir en `frontend/src/app/shared/utils/leaflet.spec.ts` un test de `defaultIcon()` con un stub mínimo de Leaflet que afirme que `iconUrl` y `shadowUrl` son rutas locales `/leaflet/...` sin `http` ni `unpkg`, y que `iconSize`/`iconAnchor` se conservan. Verificar: el test pasa con `pnpm test` (filtrado a `leaflet.spec`).

## 2. Verificación

- [x] 2.1 Ejecutar los quality gates del frontend en `frontend/`: `pnpm format`, `pnpm lint`, `pnpm test` y `pnpm build`, y verificar que todos quedan verdes. Verificar: salida sin errores y sin warnings nuevos.
- [x] 2.2 Comprobar en el build de producción que los marcadores se sirven desde el propio despliegue (archivos presentes en `dist/.../leaflet/` y ninguna referencia a `unpkg` en el bundle generado). Verificar: inspección de `dist` con `grep -r unpkg` sin resultados.

## Workflow follow-up

- Archivar el change tras revisar y aprobar la implementación.
