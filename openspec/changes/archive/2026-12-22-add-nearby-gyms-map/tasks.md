# Tasks

## 1. Componente de mapa de cercanía

- [x] 1.1 Crear `NearbyGymsMapComponent` (`frontend/src/app/features/gyms/nearby-gyms-map/`) standalone y `OnPush`, con inputs `userPosition` y `gyms`, inicializando Leaflet con `import('leaflet')` diferido en `afterNextRender` y tiles OSM con atribución, verificando que el componente compila y monta sin errores en el harness de tests
- [x] 1.2 Dibujar la ubicación del usuario como `circleMarker` diferenciado y un marcador con pin estándar por gimnasio, cada uno con `bindPopup` de su nombre, verificando con un test que el mapa crea un marcador por gimnasio y el del usuario con otro tipo de marcador
- [x] 1.3 Sincronizar marcadores y vista con un `effect` sobre `userPosition`/`gyms` (reconstruyendo el `LayerGroup` y `fitBounds` con padding, guard `ready` e `invalidateSize` tras montar), verificando con un test que cambiar `gyms` reemplaza los marcadores sin residuales
- [x] 1.4 Añadir estilos del contenedor del mapa (altura fija, `border-radius`, `overflow: hidden`, `z-index: 0`) y verificar visualmente que el mapa se ve bien con y sin gimnasios en la página

## 2. Integración en la lista de gimnasios

- [x] 2.1 En `GymsComponent`, añadir el signal local `mapVisible` (default `true`) y el control `MatSlideToggle` junto al filtro de cercanía, verificando que el toggle solo se renderiza cuando `nearbyActive()` es verdadero
- [x] 2.2 Renderizar `app-nearby-gyms-map` con `@if (nearbyActive() && mapVisible())`, pasando `LocationStore.position` y la página actual de `GymsListStore`, verificando que desactivar «Cerca de mí» oculta mapa y toggle y que ocultar con el toggle no desactiva el filtro
- [x] 2.3 Extender `gyms.component.spec.ts` con los escenarios del toggle y del render condicional del mapa (visible por defecto, oculto al apagar el toggle, ausente sin filtro), verificando que `pnpm test` pasa

## 3. Verificación

- [x] 3.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 3.2 Ejecutar `pnpm test` en `frontend/` y verificar que toda la suite pasa, incluido el nuevo spec del componente de mapa
- [x] 3.3 Verificar manualmente en el navegador (con usuario de pruebas de Keycloak): activar «Cerca de mí», confirmar mapa con ubicación diferenciada, clic en un marcador muestra el nombre, el toggle oculta/muestra sin perder el filtro y paginar actualiza los marcadores

## Workflow follow-up

- Archivar el change una vez completada la implementación y la revisión.
