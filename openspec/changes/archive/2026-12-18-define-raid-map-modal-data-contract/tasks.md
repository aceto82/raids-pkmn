# Tasks

## 1. Contrato de datos del modal

- [x] 1.1 Definir y exportar la interfaz `RaidMapModalData { raid: Raid }` en `frontend/src/app/component/raids/raid-map-modal.component.ts`, inyectar el payload con ese tipo (`inject<RaidMapModalData>(MAT_DIALOG_DATA)`) y derivar `raid` de los datos inyectados sin cambiar el comportamiento del template. Verificación: `raid-map-modal.component.spec.ts` adaptado al nuevo payload (`{ raid }` en `MAT_DIALOG_DATA`) pasa en verde (`pnpm test` en `frontend/`).
- [x] 1.2 Actualizar `RaidsComponent.openMap` (`frontend/src/app/component/raids/raids.component.ts`) para construir el payload con tipo explícito (`const data: RaidMapModalData = { raid }`) y pasarlo a `dialog.open`. Verificación: `raids.component.spec.ts` pasa en verde, incluido el caso que comprueba la apertura del modal de mapa.

## 2. Verificación integral

- [x] 2.1 Ejecutar la suite completa del frontend (`pnpm test` en `frontend/`) y verificar que pasa en verde sin regresiones.
- [x] 2.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde (requisito de AGENTS.md antes de commitear).