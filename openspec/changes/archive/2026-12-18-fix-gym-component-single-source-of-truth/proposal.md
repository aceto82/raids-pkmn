# Proposal

## Why

`GymComponent` gestiona el estado del jefe de incursión con dos fuentes paralelas sincronizadas a mano: la señal `pokemon` (objeto completo usado por la card, los tipos y el sprite) y los `FormControl` `bossId`/`bossName`, que no se renderizan en el template ni son editables por el usuario. Además, el color del gimnasio viaja como `string` sin verificación (`as GymColor` en `generate()` y fallback `?? ''` en `publish()`), sin garantía en compilación frente a la union `GymColor`. Es el punto 10 de los hallazgos importantes del frontend del informe de revisión consolidado (`revisiones/2026-12-16-informe-revision-consolidado.md`), confirmado vigente sobre el código actual tras la refactorización del componente.

## What Changes

- Eliminar los `FormControl` `bossIdControl` y `bossNameControl` de `GymComponent` y del `FormGroup`: en `generate()` y `publish()`, `bossId` y `bossName` se derivan de la señal `pokemon()`.
- Reemplazar el gate "jefe obligatorio" (hoy `bossNameControl` con `Validators.required` dentro del formulario) por una comprobación explícita `pokemon() !== null`; los botones "Generar formato" y "Publicar raid" deben permanecer deshabilitados hasta que haya un jefe seleccionado (hoy lo garantizan vía `!form.valid`).
- Tipar `gymColorControl` como `FormControl<GymColor>` (valor inicial `null`, manteniendo `Validators.required`), eliminando el cast `as GymColor` en `generate()` y el fallback `?? ''` en `publish()`.
- Tipar `gymColor` como `GymColor` en `models/raid.ts` (`Raid` y `RaidCreateRequest`), alineando la frontera TypeScript con la union del formulario. Verificado: los demás usos en el código son fixtures de test con valores válidos de la union y lecturas compatibles.
- Actualizar `gym.component.spec.ts` para el nuevo estado tipado y los nuevos tests del gate.

Sin cambios **BREAKING**: el comportamiento observable del formulario no cambia (búsqueda y selección de jefe, validaciones, generación de texto, publicación y opciones del selector de color son idénticos).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. Es un refactor puro: los requisitos observables de la spec `frontend` que cubren esta zona («Formulario de la raid», «Card del jefe de incursión», «Publicar la raid desde el formulario») describen el mismo comportamiento antes y después; solo cambian la gestión interna del estado y el tipado. Se opta explícitamente fuera de specs mediante `skip_specs: true` en `.openspec.yaml` (refactor puro, sin cambio de comportamiento a nivel de spec).

## Impact

- `frontend/src/app/component/gym/gym.component.ts`: eliminación de los controles del jefe, gate explícito de señal, `gymColorControl` tipado.
- `frontend/src/app/component/gym/gym.component.html`: condición de deshabilitado de los botones pasa a incluir la ausencia de jefe (`!form.valid || !pokemon()`); el `mat-select` de color mantiene las mismas opciones.
- `frontend/src/app/models/raid.ts`: `gymColor: GymColor` en `Raid` y `RaidCreateRequest`.
- `frontend/src/app/component/gym/gym.component.spec.ts`: tests existentes que usan `gymColorControl` y asertan `request.bossName`; nuevos tests del gate de jefe.
- No hay cambios en backend ni en la API: `gymColor` sigue viajando como string JSON; el tipado solo se endurece en el frontend (escrituras de strings arbitrarios a estos models pasarían a rechazarse en compilación).
