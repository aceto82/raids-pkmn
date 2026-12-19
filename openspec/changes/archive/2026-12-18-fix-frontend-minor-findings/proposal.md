# Proposal

## Why

El informe de revisión consolidada (`revisiones/2026-12-16-informe-revision-consolidado.md`) señaló hallazgos menores en el frontend. Su verificación contra el código actual (2026-12-18) confirmó que varios ya estaban corregidos (lógica de hora duplicada, hack `@for`, mock que mentía sobre el contrato, specs de `header.component`, `level.service` y `GymControllerTest`) y que un punto del informe era erróneo (las opciones `experimentalDecorators` y `useDefineForClassFields: false` del `tsconfig.json` siguen siendo requeridas por Angular 22, no legacy). Quedan pendientes ocho puntos de higiene interna que este change resuelve sin alterar el comportamiento de la aplicación.

## What Changes

- **Extraer la lógica de mapa duplicada**: el bbox de OpenStreetMap con magic number `0.005` está idéntico en `gym.component.ts` (`mapUrl`) y `raid-map-modal.component.ts` (`mapUrl`). Se extrae a un helper compartido, junto a `buildMapUrl` existente en `format.service.ts`.
- **Eliminar archivos muertos**: `src/styles/theme-light.scss` (no está en `angular.json` ni importado por `theme.scss`) y `src/main.css` (0 bytes, sin referencias).
- **Migrar `@ViewChild` a signal query**: `gyms.component.ts` usa `@ViewChild('searchInput', { static: true })`; Angular 22 ofrece `viewChild()`.
- **Usar `import type`** en las importaciones de interfaces/modelos (hoy ninguna lo usa).
- **Corregir fuga global en `auth.interceptor.spec.ts`**: el `beforeEach` sobrescribe la variable de módulo `navigateToLogin` sin restaurarla; añadir `afterEach` de restauración.
- **Limpiar `as never` innecesarios en `gym.component.spec.ts`**: varios objetos mockean contratos que ya encajan exacto con las interfaces (p. ej. `onPokemonSelected` recibe un `Pokemon` completo).
- **Añadir specs faltantes** para unidades sin cobertura: `gym-selected.guard` (crítico para navegación), `credentials.interceptor`, `gyms.service`, `pokemons.service`, `gym-selection.service`, `theme.service` y `app.component`.
- **(Cosmético) Detección de plataforma más robusta**: el badge ⌘/Ctrl se decide con `navigator.userAgent`; usar `navigator.userAgentData.platform` con fallback, manteniendo el comportamiento visible.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna: ningún requisito de las specs existentes cambia. Todos los puntos son refactor interno, limpieza, higiene de tests y cobertura de comportamiento ya especificado. Por ello el change lleva `skip_specs: true` en `.openspec.yaml`.

## Impact

- **Código afectado** (solo frontend):
  - `src/app/component/gym/gym.component.ts`, `src/app/component/raids/raid-map-modal.component.ts` (helper de mapa).
  - `src/app/service/format.service.ts` (helper compartido de URL de mapa OSM).
  - `src/app/component/gyms/gyms.component.ts` (signal query, detección de plataforma).
  - Imports de modelos en varios componentes/servicios (`import type`).
  - `src/app/service/auth.interceptor.spec.ts`, `src/app/component/gym/gym.component.spec.ts` (higiene de tests).
  - Nuevos archivos `*.spec.ts` para las unidades sin cobertura.
  - Eliminación de `src/styles/theme-light.scss` y `src/main.css`.
- **Sin impacto** en backend, API, dependencias ni comportamiento observable del usuario.
- **Verificación**: `pnpm test`, `pnpm lint` y `pnpm format` en verde en `frontend/`.
