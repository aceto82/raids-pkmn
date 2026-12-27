# Tasks

## 1. Externalizar los templates inline de los mapas

- [x] 1.1 Mover el template inline de `GymMapPickerComponent` a
      `gym-map-picker.component.html` conmutando a `templateUrl` (markup idéntico:
      `#mapContainer`, `role="region"`, `aria-label`). Verificación:
      `gym-map-picker.component.spec.ts` pasa sin cambios.
- [x] 1.2 Mover el template inline de `NearbyGymsMapComponent` a
      `nearby-gyms-map.component.html` conmutando a `templateUrl`. Verificación:
      `nearby-gyms-map.component.spec.ts` pasa sin cambios.

## 2. Budgets ajustados a la medición

- [x] 2.1 Fijar en `angular.json` los budgets `initial` en `maximumWarning: 750kB`
      y `maximumError: 1MB` (medición 2026-12-27: 548.63 kB raw), manteniendo
      `anyComponentStyle` 3 kB / 4 kB. Verificación: `pnpm build` en verde sin
      warnings de budget.

## 3. Preloading de las rutas lazy alcanzables

- [x] 3.1 Implementar la estrategia de preloading propia (design D3): precarga
      las rutas lazy sin guard (`raids`, `nuevo`, `mios`) tras la navegación
      inicial, omite `admin` y `formato`, y traga/loguea errores de preload sin
      afectar el arranque; registrarla con `withPreloading` en `app.config.ts`.
      Verificación: test unitario de la estrategia que comprueba que las rutas
      guardadas no se precargan y las alcanzables sí.
- [x] 3.2 Verificar que el bundle inicial no crece: `pnpm build` sigue bajo los
      budgets nuevos y el total inicial se mantiene en ~548 kB (la precarga no
      forma parte del graph inicial).

## 4. Factoría compartida de test y harnesses

- [x] 4.1 Crear `src/app/testing/factories.ts` con `buildRaid`, `buildRaidPage`,
      `buildGym` y `buildGymPage` (overrides parciales). Verificación: compila y
      `pnpm lint` verde.
- [x] 4.2 Refactorizar `raids.component.spec.ts` para usar la factoría
      (design D4), conservando todas las aserciones existentes y los selectores
      DOM actuales: los harnesses de Material/CDK quedaron descartados por
      incompatibilidad con el setup zoneless (verificación empírica, D4).
      Verificación: el spec pasa con el mismo número de tests o más (35/35).
- [x] 4.3 Refactorizar `gyms.component.spec.ts` igual que 4.2 (factoría;
      harnesses descartados, ver D4). Verificación: el spec pasa con el mismo
      número de tests o más (21/21).

## 5. Axe en la suite e2e

- [x] 5.1 Añadir `@axe-core/playwright` a `e2e/package.json` (lockfile
      actualizado) y crear `e2e/tests/a11y-axe.spec.ts`: recorre inicio,
      `/raids` y `/nuevo` con la sesión de prueba existente, falla ante
      violaciones `serious`/`critical` e anota las `minor`/`moderate` como
      advertencia (spec `e2e-testing`, requisito axe). Verificación: el spec
      compila y ejecuta contra el stack local (pedir al usuario las credenciales
      de pruebas; no asumir credenciales).
- [x] 5.2 Resolver las violaciones `serious`/`critical` que aparezcan en el
      primer escaneo (arreglos acotados de markup/aria dentro del change; si
      requieren rediseño, registrar un change propio y documentarlo).
      Verificación: `e2e/tests/a11y-axe.spec.ts` en verde.

## 6. Puertas de calidad

- [x] 6.1 Ejecutar `pnpm format`, `pnpm lint`, `pnpm test` y `pnpm build` en
      `frontend/` y verificar que todo queda en verde (395/395 tests, 45
      archivos; build 550.58 kB inicial sin warnings de budget).
- [x] 6.2 Ejecutar `openspec validate frontend-review-followups` y verificar
      que el change es válido.

## Workflow follow-up

- Archivar el change tras completar la implementación y las verificaciones.