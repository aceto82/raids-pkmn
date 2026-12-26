# Proposal

## Why

Los dos mapas Leaflet del frontend duplican la misma infraestructura: centro
por defecto (Bucaramanga), configuración de la capa de tiles de OpenStreetMap
con su atribución, la factory de iconos desde `unpkg` y la carga diferida de
Leaflet (`import('leaflet')` con normalización del `default`). Además,
`NearbyGymsMapComponent` aún no protege la inicialización asíncrona contra la
destrucción del componente durante la carga diferida — la carrera que ya se
corrigió en `GymMapPickerComponent` (change
`fix-gym-map-picker-destroy`). Centralizar esa infraestructura en un helper
compartido elimina la duplicación y hace que la protección contra la carrera
sea común a ambos mapas.

## What Changes

- Nuevo helper compartido `frontend/src/app/shared/utils/leaflet.ts` con el
  centro por defecto, la carga diferida de Leaflet, la creación del mapa con
  su capa de tiles y la factory del icono por defecto.
- `GymMapPickerComponent` y `NearbyGymsMapComponent` adoptan el helper: su
  inicialización pasa por el mismo punto de entrada y la protección contra la
  destrucción durante la carga diferida queda centralizada (ambos liberan el
  mapa en `ngOnDestroy`, sin cambios de comportamiento visible).
- Tests del helper y cobertura de la destrucción durante la carga en el mapa
  de cercanía, espejo de los ya existentes en el picker.
- No hay cambios de API, de comportamiento visible ni de datos.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio se ajusta a una capacidad existente. -->

### Modified Capabilities

- `frontend`: el mapa de cercanía SHALL liberar sus recursos al destruirse y
  no SHALL inicializarse si la destrucción ocurre mientras Leaflet se carga,
  igual que el mapa del formulario de gimnasio.

## Impact

- Código afectado: `frontend/src/app/shared/utils/leaflet.ts` (nuevo),
  `frontend/src/app/features/gyms/gym-form/gym-map-picker.component.ts`,
  `frontend/src/app/features/gyms/nearby-gyms-map/nearby-gyms-map.component.ts`
  y sus specs.
- Sin impacto en backend, API REST, dependencias ni configuración.
