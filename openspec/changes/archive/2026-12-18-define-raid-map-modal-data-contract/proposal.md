# Proposal

## Why

El punto 16 de "Hallazgos importantes del Frontend" de la revisión consolidada (`revisiones/2026-12-16-informe-revision-consolidado.md`) señala que `RaidMapModalComponent` inyecta los datos del diálogo con `inject<Raid>(MAT_DIALOG_DATA)` sin un contrato compartido. Verificado sobre el código actual y Angular Material 22.3.0: `MAT_DIALOG_DATA` es `InjectionToken<any>` y `MatDialogConfig.data` tampoco está tipado, de modo que no existe verificación en compilación entre lo que `RaidsComponent.openMap` pasa (`data: raid`, un `Raid` suelto) y lo que el modal espera. Si alguien cambia la forma del payload (envolverlo, renombrar un campo o pasar otro objeto), el fallo solo aparece en runtime (`raid.gym` sería `undefined` al renderizar el template).

## What Changes

- Definir la interfaz nombrada `RaidMapModalData { raid: Raid }`, exportada desde `raid-map-modal.component.ts`, como contrato único del payload del modal.
- `RaidMapModalComponent` inyecta el diálogo con ese tipo y deriva `raid` de los datos inyectados.
- `RaidsComponent.openMap` construye el payload con tipo explícito (`const data: RaidMapModalData = { raid }`), de modo que cualquier deriva de la forma se detecta en compilación en ambos extremos.
- **Sin cambios de comportamiento**: refactor interno; el modal muestra el mismo mapa, la misma dirección y las mismas coordenadas.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. Este cambio es un refactor puro: no cambia ningún requisito a nivel de comportamiento. El requisito existente «Modal de mapa al seleccionar una raid» (`openspec/specs/frontend/spec.md`) describe comportamiento observable por el usuario, que no se modifica; los detalles de tipado del payload son internos. Por eso el change marca `skip_specs: true`.

## Impact

- **Código**: `frontend/src/app/component/raids/raid-map-modal.component.ts` y `frontend/src/app/component/raids/raids.component.ts` (único llamador de `openMap`).
- **APIs/dependencias**: ninguna nueva.
- **Tests**: `raid-map-modal.component.spec.ts` y `raids.component.spec.ts` deben seguir en verde, adaptándose a la nueva forma del payload; `pnpm test`, `pnpm format` y `pnpm lint` en verde antes de commitear (requisito de AGENTS.md).