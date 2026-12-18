# Tasks

## 1. Fuente única de verdad del jefe en `GymComponent`

- [x] 1.1 Eliminar `bossIdControl` y `bossNameControl` de `frontend/src/app/component/gym/gym.component.ts` (declaraciones y entrada del `FormGroup`), derivar `bossId`/`bossName` de la señal `pokemon()` en `generate()` y `publish()`, y gatear ambas rutas con `pokemon() !== null`; actualizar en `gym.component.html` la condición de deshabilitado de los botones "Generar formato" y "Publicar raid" para incluir la ausencia de jefe (`!form.valid || !pokemon()`, y `publishing()` en el de publicar). Verificación: `pnpm build` compila y el test existente que afirma `request.bossName` sigue pasando.
- [x] 1.2 Añadir tests en `frontend/src/app/component/gym/gym.component.spec.ts` para el nuevo gate: sin jefe seleccionado los botones permanecen deshabilitados aunque el resto del formulario sea válido, y tras seleccionar un jefe la raid publicada incluye `bossId`/`bossName` derivados de la señal. Verificación: `pnpm test` pasa.

## 2. Color del gimnasio tipado

- [x] 2.1 Tipar `gymColorControl` como `FormControl<GymColor>` con valor inicial `null` y `Validators.required` en `gym.component.ts`; eliminar el cast `as GymColor` en `generate()` y el fallback `?? ''` en `publish()`. Verificación: `pnpm build` compila y no queda ningún cast `as GymColor` en el componente.
- [x] 2.2 Tipar `gymColor` como `GymColor` en `Raid` y `RaidCreateRequest` dentro de `frontend/src/app/models/raid.ts` (importando `GymColor` de `models/raid-form`). Verificación: `pnpm build` compila toda la app (los fixtures de test usan valores válidos de la union).
- [x] 2.3 Ajustar los tests que tocan `gymColor` (`gym.component.spec.ts` y fixtures de servicios/componentes de raids) si el nuevo tipado o el valor inicial `null` lo requieren. Verificación: `pnpm test` pasa.

## 3. Verificación final

- [x] 3.1 Ejecutar `pnpm lint`, `pnpm format:check` y `pnpm test` en `frontend/`. Verificación: los tres comandos quedan en verde (lint y format obligatorios antes de commitear según `AGENTS.md`).
- [x] 3.2 Prueba manual de humo del formulario de gym: seleccionar gimnasio → buscar y seleccionar jefe → generar texto → publicar. Para la autenticación, pedir al usuario el usuario y la contraseña con los que debe autenticarse (no usar credenciales asumidas ni escritas en el repositorio). Verificación: el comportamiento es idéntico al actual (botones deshabilitados sin jefe, texto generado y raid publicada correctos).

## Workflow follow-up

- Archivar el change (`openspec archive fix-gym-component-single-source-of-truth`) cuando la implementación y la revisión estén completas.
