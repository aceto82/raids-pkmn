# Design

## Context

`GymMapPickerComponent` y `NearbyGymsMapComponent` duplican: el centro por
defecto (7.1193, -73.1198), la capa de tiles de OpenStreetMap con atribución,
la factory de iconos desde `unpkg` (mismo `iconUrl`/`shadowUrl`/`iconSize`/
`iconAnchor`) y la carga diferida de Leaflet con normalización del `default`
del módulo. El picker ya protege su `initMap()` con una bandera `destroyed`
tras el `await import('leaflet')` (change `fix-gym-map-picker-destroy`); el
mapa de cercanía no. La convención de utilidades compartidas es
`frontend/src/app/shared/utils/<nombre>.ts` con spec colocalizado e import vía
`@shared/utils/<nombre>` (p. ej. `osm.ts`, `geo-distance.ts`). Ver
`proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Un único punto de entrada para cargar Leaflet, crear el mapa con su capa de
  tiles y obtener el icono por defecto.
- La protección contra la destrucción durante la carga diferida vive en el
  helper, no en cada componente.
- Sin cambios de comportamiento visible en ninguno de los dos mapas.

**Non-Goals:**

- Extraer un componente base o clase compartida: los dos mapas difieren en
  comportamiento (interactivo vs. solo lectura) y en sus `inputs`.
- Cambiar zooms, estilos de marcadores, popups ni `fitBounds`.
- Refactorizar `raid-map-modal` (usa el embed de OSM, no Leaflet).

## Decisions

### 1. Módulo plano `shared/utils/leaflet.ts`, sin Angular

Funciones puras sin inyección de dependencias, siguiendo el precedente de
`osm.ts`/`geo-distance.ts`. API propuesta:

- `DEFAULT_CENTER: { latitude: number; longitude: number }` — tipo local
  propio del helper (no se importa `GeoPosition` desde `core`, para no acoplar
  `shared` a `core`).
- `loadLeaflet(): Promise<typeof import('leaflet')>` — `import('leaflet')` con
  normalización del `default`, un solo sitio.
- `createLeafletMap(container, center, zoom, isDestroyed): Promise<{ L, map } | null>`
  — carga Leaflet, comprueba `isDestroyed()` tras el `await` y retorna `null`
  si el componente ya se destruyó; si no, crea el mapa con `setView` y añade
  la capa de tiles con su atribución. Devuelve `{ L, map }` para que cada
  componente siga usando `L` y `map` como hoy.
- `defaultIcon(L): L.Icon` — la factory de iconos compartida.

Alternativa descartada: un servicio Angular inyectable — innecesario, no hay
estado ni configuración que inyectar; un servicio añadiría boilerplate sin
beneficio.

### 2. La bandera de destrucción sigue en el componente, la comprobación en el helper

Cada componente mantiene `destroyed` (fijada en `ngOnDestroy`) y pasa
`() => this.destroyed` a `createLeafletMap`. Así el guard deja de ser código
duplicado pero la semántica de destrucción sigue siendo local a cada
componente. `NearbyGymsMapComponent` adopta el mismo patrón que el picker; el
picker elimina su guard inline y su normalización de `default`, que pasan a
vivir en el helper.

### 3. `ngOnDestroy` no cambia de forma

Ambos componentes siguen llamando a `map?.remove()` y anulando sus referencias
en `ngOnDestroy` (el picker además `marker`, el mapa de cercanía además
`markersLayer` y `leaflet`). `map.remove()` elimina también los listeners y
las layers hijas. El helper no devuelve un `destroy()` propio: la API de
Leaflet ya lo cubre y un wrapper sería una indirección sin valor.

### 4. Tests: helper + destrucción durante la carga en el mapa de cercanía

- `leaflet.spec.ts`: `DEFAULT_CENTER` estable; `createLeafletMap` con
  `isDestroyed` que retorna `true` no crea mapa (verificado con un contenedor
  sin clase `leaflet-container`); con `false` crea el mapa y la capa de tiles.
- `nearby-gyms-map.component.spec.ts`: nuevo test de destrucción antes de que
  resuelva la importación diferida, espejo del ya existente en el picker.
- Los tests existentes de ambos componentes deben seguir pasando sin cambios
  de comportamiento.

## Risks / Trade-offs

- [Cambiar el orden de inicialización en `initMap` puede alterar el
  `invalidateSize()` del mapa de cercanía] → Mitigación: conservar el orden
  actual (crear mapa → tiles → layer de marcadores → `ready` →
  `invalidateSize`) y verificar con los tests existentes.
- [El helper devuelve `null` y obliga a los componentes a ramificar] →
  Mitigación: el chequeo es una sola guarda (`if (!created) return`) en el
  mismo lugar donde hoy está el guard del picker.
