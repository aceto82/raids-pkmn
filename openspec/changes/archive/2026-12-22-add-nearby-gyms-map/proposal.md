# Proposal

## Why

Al activar el filtro «Cerca de mí» en la lista de gimnasios, el usuario solo ve
tarjetas ordenadas por distancia, sin una referencia espacial de dónde está él
respecto a los gimnasios cercanos. Un mapa con la ubicación del usuario y los
gimnasios de la página actual hace evidente esa relación espacial y permite
identificar rápidamente el gimnasio más próximo, sin salir del flujo de
selección.

## What Changes

- Al activar el filtro «Cerca de mí» en la pantalla de lista de gimnasios, se
  muestra un mapa (Leaflet/OpenStreetMap) con la ubicación del usuario y los
  gimnasios de la página actual.
- La ubicación del usuario se diferencia visualmente de los marcadores de los
  gimnasios.
- Al hacer clic en el marcador de un gimnasio se muestra su nombre.
- Se añade un toggle para ocultar/mostrar el mapa, visible solo mientras el
  filtro de cercanía está activo y con el mapa abierto por defecto; ocultar el
  mapa no desactiva el filtro.
- El mapa solo aparece en la lista principal de gimnasios: no se toca «Mis
  gimnasios», el panel de administración ni la pantalla de raids.

## Capabilities

### New Capabilities

<!-- Ninguna: el comportamiento se integra en la capacidad `frontend` existente. -->

### Modified Capabilities

- `frontend`: el requisito «Filtro de cercanía con geolocalización en el listado
  de gimnasios» se amplía con el mapa de cercanía (visualización de la ubicación
  del usuario y de los gimnasios de la página, diferenciación de marcadores,
  nombre al hacer clic y toggle de visibilidad).

## Impact

- Frontend únicamente: `frontend/src/app/features/gyms/gyms.component.ts`,
  `gyms.component.html` y `gyms.component.scss`, más un nuevo componente de
  mapa bajo `frontend/src/app/features/gyms/`.
- Sin cambios de backend, API ni dependencias nuevas: Leaflet y sus tipos ya
  están instalados y `LocationStore` ya expone la posición del usuario.
- El mapa reutiliza los datos ya cargados (página actual de `GymsListStore` y
  `LocationStore.position`), sin peticiones adicionales.
