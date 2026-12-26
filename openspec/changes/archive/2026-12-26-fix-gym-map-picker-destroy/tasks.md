# Tasks

## 1. Limpieza del mapa al destruir el componente

- [x] 1.1 Implementar `OnDestroy` en `GymMapPickerComponent`: `ngOnDestroy()` llama a `map?.remove()` y anula `map` y `marker`, espejo de `NearbyGymsMapComponent`; verificar que el componente compila y `pnpm lint` en `frontend/` queda verde
- [x] 1.2 Añadir un guard de destrucción tras el `await import('leaflet')` en `initMap()` para no inicializar el mapa si el componente ya se destruyó; verificar que el flujo normal (clic, arrastre, sincronización con los campos numéricos) sigue funcionando en `pnpm test`

## 2. Tests

- [x] 2.1 Crear `gym-map-picker.component.spec.ts` con Leaflet real (sin mocks del módulo): crear el fixture, esperar la inicialización del mapa y destruirlo con `fixture.destroy()`, verificando que no hay error y el contenedor queda sin mapa activo; verificar que `pnpm test` pasa
- [x] 2.2 Cubrir el escenario de destrucción durante la carga diferida de Leaflet en el mismo spec (destruir el fixture antes de que resuelva la importación) y verificar que `pnpm test` pasa; si el timing no es reproducible de forma fiable, documentar el hueco en la tarea y dejar el guard cubierto solo por revisión

## 3. Verificación

- [x] 3.1 Ejecutar los quality gates del frontend (`pnpm format`, `pnpm lint`, `pnpm test`, `pnpm build`) y verificar que quedan en verde

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
