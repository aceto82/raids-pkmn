# Proposal

## Why

Durante las pruebas E2E del rediseño UI aparecieron tres errores/avisos en el frontend: (1) el favicon devuelve 404 porque no existe; (2) Angular muestra el warning "disabled attribute with reactive form directive" por el atributo `[disabled]` sobre un input con `formControl` en la búsqueda de Pokémon; (3) el iframe del mapa queda bloqueado porque `www.openstreetmap.org` envía la CSP `frame-ancestors 'self'`, impidiendo enmarcar su página principal.

## What Changes

- Añadir un favicon SVG con las letras "RP" en `frontend/public/` y enlazarlo en `index.html` (elimina el 404).
- Eliminar el atributo `[disabled]` del input de búsqueda de Pokémon y gestionar el estado deshabilitado del control de forma programática (elimina el warning de Angular).
- Cambiar la URL del mapa al endpoint oficial de embedding `https://www.openstreetmap.org/export/embed.html` con `bbox` y `marker` (desbloquea el iframe bajo la CSP de OSM).

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `frontend`: se modifica el requisito "Mostrar el gimnasio en el formulario" para que el mapa se muestre mediante el endpoint de embedding de OpenStreetMap (la página principal de OSM bloquea el framing con `frame-ancestors 'self'`). El resto del comportamiento del formulario no cambia.

## Impact

- `frontend/src/index.html` (link del favicon), nuevo `frontend/public/favicon.svg`.
- `frontend/src/app/component/pokemon-search/pokemon-search.component.ts` (atributo disabled).
- `frontend/src/app/component/gym/gym.component.ts` (computed `mapUrl`).
- Sin cambios en backend, API ni dependencias.