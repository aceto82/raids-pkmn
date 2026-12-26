# Tasks

## 1. Helper compartido de Leaflet

- [x] 1.1 Crear `frontend/src/app/shared/utils/leaflet.ts` con `DEFAULT_CENTER`, `loadLeaflet()`, `createLeafletMap(container, center, zoom, isDestroyed)` (con guard tras el `await` y capa de tiles con atribución) y `defaultIcon(L)`; verificar que compila con `tsc --noEmit -p tsconfig.app.json`
- [x] 1.2 Crear `frontend/src/app/shared/utils/leaflet.spec.ts`: `createLeafletMap` con `isDestroyed` verdadero no crea mapa y con falso crea el mapa con su capa de tiles; verificar que `pnpm test` pasa

## 2. Adopción en los dos mapas

- [x] 2.1 Migrar `GymMapPickerComponent` al helper (eliminar su guard inline y la normalización de `default`, usar `DEFAULT_CENTER` y `defaultIcon`); verificar que su spec sigue pasando en `pnpm test`
- [x] 2.2 Migrar `NearbyGymsMapComponent` al helper (mismo patrón, con `invalidateSize()` tras la inicialización) y añadir el test de destrucción antes de que resuelva la importación diferida; verificar que su spec pasa en `pnpm test`

## 3. Verificación

- [x] 3.1 Ejecutar los quality gates del frontend (`pnpm format`, `pnpm lint`, `pnpm test`, `pnpm build`) y verificar que quedan en verde

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
