# Proposal

## Why

`GymMapPickerComponent` nunca libera el mapa de Leaflet que crea: no implementa
`ngOnDestroy`, así que al cerrar o navegar fuera del formulario de gimnasio la
instancia del mapa y sus listeners (`click`, `dragend`) quedan vivos. Es el
hallazgo P1.1 del informe de revisión frontend del 2026-12-26
(`revisiones/2026-12-26-informe-revision-frontend.md`).

## What Changes

- `GymMapPickerComponent` implementa `OnDestroy` y libera el mapa de Leaflet
  (`map.remove()`) y sus referencias al destruirse, siguiendo el patrón ya
  establecido en `NearbyGymsMapComponent`.
- Se evita crear el mapa si el componente se destruye antes de que termine la
  carga diferida (`import('leaflet')`): un guard tras el `await` impide
  inicializar Leaflet sobre un contenedor ya desmontado.
- Se añade un test que verifica la limpieza al destruir el componente.
- No hay cambios de API, de comportamiento visible ni de datos.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio se ajusta a una capacidad existente. -->

### Modified Capabilities

- `frontend`: el mapa interactivo del formulario de gimnasio SHALL liberar sus
  recursos de Leaflet al destruirse el componente, y no SHALL inicializarse si
  la destrucción ocurre durante la carga diferida de Leaflet.

## Impact

- Código afectado: `frontend/src/app/features/gyms/gym-form/gym-map-picker.component.ts`
  y su spec (nuevo).
- Sin impacto en backend, API REST, dependencias ni configuración.
