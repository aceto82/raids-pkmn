# Proposal

## Why

Los marcadores de los mapas Leaflet (picker del formulario de gimnasio y mapa de cercanía) cargan sus imágenes desde el CDN `unpkg` en runtime, en contra de la decisión de auto-hospedar assets del repo (fuentes e iconos de Material ya se sirven desde el propio bundle). Si el CDN no está disponible, los marcadores se rompen; además las URLs están pinneadas a Leaflet `1.9.4` mientras la dependencia usa `^1.9.4`, así que pueden derivar de la versión instalada. Es el hallazgo P3 de `revisiones/2026-12-26-informe-revision-frontend.md` que quedó pendiente tras la extracción de `shared/utils/leaflet.ts`.

## What Changes

- Servir las imágenes de marcador de Leaflet (`marker-icon.png`, `marker-shadow.png`) desde el propio despliegue del frontend, sin peticiones a `unpkg` en runtime.
- Copiar esas imágenes desde `node_modules/leaflet/dist/images/` en el build mediante una entrada de `assets` en `angular.json`, de modo que se sincronicen automáticamente con la versión de la dependencia (sin binarios versionados en git).
- Apuntar las constantes de icono de `shared/utils/leaflet.ts` a rutas locales del despliegue.
- Añadir un test que verifica que `defaultIcon()` usa rutas locales y no referencias a CDN.
- Sin cambios de comportamiento visible: mismo pin, mismo tamaño y ancla; los tiles de OpenStreetMap siguen siendo remotos (fuera de alcance).

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `frontend`: se añade el requirement de iconos de marcador de Leaflet autohospedados, extendiendo el principio de auto-hospedado ya vigente para fuentes de iconos a las imágenes de marcador de los mapas.

## Impact

- `frontend/angular.json`: nueva entrada en `assets` para las imágenes de marcador de Leaflet.
- `frontend/src/app/shared/utils/leaflet.ts`: constantes de URL de icono a rutas locales; comentarios actualizados.
- `frontend/src/app/shared/utils/leaflet.spec.ts`: test nuevo sobre las rutas del icono por defecto.
- Sin cambios de API, backend, dependencias nuevas ni comportamiento de usuario. Los componentes consumidores (`gym-map-picker`, `nearby-gyms-map`) no cambian: ya consumen `defaultIcon()` desde el módulo compartido.
