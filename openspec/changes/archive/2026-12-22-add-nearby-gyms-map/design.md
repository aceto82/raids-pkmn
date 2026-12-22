# Design

## Context

Ver `proposal.md` para la motivación y la spec delta para el comportamiento
exigible. Estado actual relevante:

- `GymsComponent` ya expone `nearbyActive` (de `LocationStore.enabled`) y el
  listado de la página actual vía `GymsListStore.gyms`; `LocationStore.position`
  guarda la posición del usuario sin borrarla al desactivar el filtro.
- Leaflet 1.9.4 y `@types/leaflet` ya están instalados y `leaflet.css` ya se
  carga globalmente en `angular.json`; `GymMapPickerComponent` ya establece el
  patrón: `import('leaflet')` diferido en `afterNextRender`, tiles de
  OpenStreetMap con atribución ODbL, `OnPush` y limpieza implícita al destruir el
  componente.
- `Gym` ya trae `coordinates` y, con el filtro activo, `distanceKm`.

## Goals / Non-Goals

**Goals:**

- Componente de mapa de solo lectura, reutilizable y testeable, alimentado
  exclusivamente por las señales que ya existen (posición y página actual).
- El mapa se monta/desmonta con el toggle: ocultar destruye la instancia de
  Leaflet, mostrar la recrea desde cero (sin estado de mapa residual).
- Sin peticiones nuevas: el mapa consume lo que ya trajo el listado.

**Non-Goals:**

- No mostrar todos los gimnasios del radio (solo la página actual), ni cambiar
  el backend ni la paginación.
- No añadir el mapa a «Mis gimnasios», administración ni raids.
- No hacer que el clic en un marcador seleccione el gimnasio ni navegue al
  formulario: solo muestra el nombre.
- No persistir la preferencia de visibilidad del mapa.

## Decisions

### 1. Nuevo componente `NearbyGymsMapComponent` bajo `features/gyms/`

Un componente standalone `app-nearby-gyms-map` con inputs `userPosition`
(`GeoPosition | null`) y `gyms` (`Gym[]`), siguiendo el patrón de
`GymMapPickerComponent`: `afterNextRender` + `import('leaflet')` diferido,
`ChangeDetectionStrategy.OnPush`, tiles OSM con atribución. Se prefiere un
componente dedicado frente a extender el picker porque el picker es un editor
interactivo (clic/arrastre emite coordenadas) y este mapa es de solo lectura
con múltiples marcadores; mezclarlos acoplaría dos responsabilidades.

### 2. Marcador del usuario diferenciado con `circleMarker`

El usuario se dibuja como un `circleMarker` (punto con anillo, p. ej. azul con
borde blanco) y los gimnasios con el pin estándar de Leaflet ya usado en el
picker. Se prefiere `circleMarker` frente a un `divIcon` personalizado o una
segunda imagen de pin porque no requiere assets ni CSS extra y la
diferenciación es inequívoca a cualquier zoom; un `divIcon` queda como
alternativa si el diseño final exige un estilo más elaborado.

### 3. Nombre del gimnasio con `bindPopup` al hacer clic

Cada marcador de gimnasio usa `bindPopup(nombre)`: Leaflet muestra el popup
solo al hacer clic, que es exactamente el comportamiento pedido, sin necesidad
de gestionar tooltips ni de emitir eventos al padre. El popup solo contiene el
nombre; no se añade dirección ni distancia para no duplicar la tarjeta.

### 4. Enmarcado con `fitBounds` sobre usuario + gimnasios

Al inicializar y cuando cambien `userPosition` o `gyms` (vía `effect`), el mapa
llama a `fitBounds` sobre la colección de puntos (usuario + gimnasios de la
página) con un pequeño padding. Con un solo gimnasio o sin gimnasios, el
enmarcado se centra en la ubicación del usuario. Se prefiere `fitBounds`
frente a un zoom fijo centrado en el usuario porque el radio puede ser de
10–55 km y un zoom fijo dejaría gimnasios fuera de vista.

### 5. Toggle en `GymsComponent`, estado local y render condicional

`GymsComponent` gana un signal local `mapVisible` (default `true`) y un control
`MatSlideToggle` (módulo `MatSlideToggleModule`, aún no usado en la app) junto a
la zona del filtro de cercanía. El mapa se renderiza con
`@if (nearbyActive() && mapVisible())`, por lo que:

- sin filtro no hay ni mapa ni toggle;
- ocultar destruye el componente y su instancia de Leaflet; mostrar lo recrea;
- desactivar «Cerca de mí» limpia ambos automáticamente por `nearbyActive()`.

Se prefiere `MatSlideToggle` frente a un `MatCheckbox` o un botón de icono
porque el usuario pidió un «toggle button» y el switch expresa mejor el estado
binario de visibilidad; el estado queda en el componente (no en
`GymsListStore` ni en `LocationStore`) porque es puramente de presentación y
no debe sobrevivir a la navegación.

### 6. Sincronización de marcadores con `effect`

El componente mantiene un `LayerGroup` de marcadores y, en un `effect` sobre
`userPosition` y `gyms`, reconstruye el grupo y reenmarca con `fitBounds`.
Reconstruir en lugar de hacer diff por id es suficiente para una página de 8
gimnasios y garantiza que al paginar o cambiar el radio no queden marcadores
residuales. El efecto se guarda hasta que el mapa esté listo (misma técnica
`ready` del picker) y se destruye con el componente; `invalidateSize` se
invoca tras montar para corregir el tamaño cuando el contenedor aparece.

## Risks / Trade-offs

- [El mapa solo muestra la página actual] → Es la decisión acordada: el mapa
  debe reflejarse con la lista visible, no prometer cobertura de todo el
  radio. El spec lo deja explícito.
- [Leaflet y tiles externos] → Sin dependencia nueva: el CSS ya se carga
  globalmente y los tiles son los mismos que el picker. La atribución ODbL se
  mantiene obligatoriamente.
- [El `effect` de sincronización corre antes de que Leaflet cargue] → Guard
  `ready` como en el picker; sin él, `fitBounds` sobre un mapa inexistente
  rompería la inicialización.
- [Ocultar/mostrar recrea el mapa] → Coste aceptable (re-carga de tiles) a
  cambio de no gestionar `invalidateSize` ni estado oculto; el trade-off es
  deliberado y documentado en la decisión 5.

## Migration Plan

Cambio puramente de frontend, sin migración de datos ni de API. Desplegar con
el resto del frontend; rollback = revertir el commit, sin efectos colaterales
(ningún estado persistido nuevo).
