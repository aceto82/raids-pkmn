# Tasks

## 1. Setup del builder Vitest

- [x] 1.1 Instalar `vitest` y `jsdom` como devDependencies en `frontend/package.json` y verificar que `pnpm install` resuelve sin errores
- [x] 1.2 Cambiar el builder del target `test` en `frontend/angular.json` a `@angular/build:unit-test`, conservando `tsConfig`, `assets` y `styles`, y verificar que `pnpm test --watch=false` arranca con Vitest (aunque aún falle por specs Jasmine)
- [x] 1.3 Quitar `types: ["jasmine"]` de `frontend/tsconfig.spec.json` y verificar que el type-check de specs no reporta errores de tipos Jasmine

## 2. Porting de specs sin DOM pesado

- [x] 2.1 Portar los specs de utils y servicios (`shared/utils/*`, `core/http/*`, `core/theme/*`, `core/geolocation/*`) a la API de Vitest (`vi.fn()`, `vi.useFakeTimers()`), sin cambiar expectativas, y verificar que pasan con `pnpm test --watch=false`
- [x] 2.2 Portar los specs de stores (`location.store`, `gyms-list.store`, etc.) a la API de Vitest y verificar que pasan con `pnpm test --watch=false`

## 3. Porting de specs con TestBed y timers

- [x] 3.1 Portar los specs de componentes y servicios con `TestBed` que no usan Leaflet (gyms, listas, pager, type-pill, guards) a la API de Vitest y verificar que pasan con `pnpm test --watch=false`
- [x] 3.2 Portar `raid-realtime.service.spec.ts` (el spec más sensible a timers: `jasmine.clock` → `vi.useFakeTimers()` / `advanceTimersByTime`) y verificar que los tests de reconexión SSE pasan con `pnpm test --watch=false`

## 4. Porting de specs de Leaflet

- [x] 4.1 Portar los specs de mapas (`gym-map-picker`, `nearby-gyms-map`, `leaflet.spec`) a la API de Vitest y verificar que pasan bajo `jsdom` con `pnpm test --watch=false`; si un spec falla por APIs de DOM no implementadas en `jsdom`, mockear Leaflet en el spec y verificar que pasa
- [x] 4.2 Confirmar que la suite completa (los 44 archivos `*.spec.ts`) pasa con `pnpm test --watch=false` y que no queda ningún uso de `jasmine.` ni de `fakeAsync`/`tick` en `frontend/src`

## 5. Poda de dependencias y CI

- [x] 5.1 Eliminar de `frontend/package.json` las dependencias `karma`, `karma-chrome-launcher`, `karma-coverage`, `karma-jasmine`, `karma-jasmine-html-reporter` y `@types/jasmine`, regenerar `pnpm-lock.yaml` y verificar que `pnpm install --frozen-lockfile` y `pnpm test --watch=false` siguen en verde
- [x] 5.2 Simplificar `.github/workflows/frontend-ci.yml`: quitar el paso `setup-chrome`, el env `CHROME_BIN` y el flag `--browsers`, dejando `pnpm test --watch=false`, y verificar que el workflow pasa en un push o PR
- [x] 5.3 Ejecutar `pnpm lint` y `pnpm format:check` en `frontend/` y verificar que ambos quedan en verde

## Workflow follow-up

- Verificar que la suite E2E de Playwright (`e2e/`) no se vio afectada (no debe requerir cambios).
- Archivar el change una vez verificada la implementación contra la spec `frontend-ci`.
