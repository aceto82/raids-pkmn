# Proposal

## Why

Los tests unitarios del frontend corren sobre Karma + Jasmine con un Chrome
headless aprovisionado en CI, lo que obliga a mantener un browser en el runner,
un launcher custom y una configuración de Karma ajena al resto del stack.
Angular 22 ya incluye el builder `@angular/build:unit-test`, que ejecuta los
tests con Vitest sobre un DOM emulado sin browser real: la migración elimina
esa fricción sin perder cobertura de la suite actual de 44 archivos `*.spec.ts`.

## What Changes

- **BREAKING (herramienta de tests):** el target `test` de `angular.json` pasa
  del builder `@angular/build:karma` al builder `@angular/build:unit-test`
  (Vitest), manteniendo el script `pnpm test` como contrato público.
- Se instalan `vitest` y `jsdom` como dependencias de desarrollo y se eliminan
  `karma`, `karma-chrome-launcher`, `karma-coverage`, `karma-jasmine`,
  `karma-jasmine-html-reporter` y `@types/jasmine`.
- Los 44 archivos `*.spec.ts` se portan a la API de Vitest: los `describe`/`it`/
  `expect` se conservan y las APIs Jasmine (`jasmine.createSpy`,
  `jasmine.clock`, `fakeAsync`/`tick`) se reemplazan por sus equivalentes
  (`vi.fn()`, `vi.useFakeTimers()`, etc.). Sin cambios en el código de
  producción ni en lo que cada test verifica.
- `tsconfig.spec.json` deja de declarar `types: ["jasmine"]`.
- El workflow `frontend-ci` deja de descargar Chrome y de pasar
  `CHROME_BIN`/`--browsers`: los tests corren en un solo proceso Node con
  `jsdom`, sin aprovisionar browser.
- No se introduce un gate de coverage: `karma-coverage` estaba instalado pero
  ni `angular.json` ni CI lo activaban; el estado se preserva.

## Capabilities

### New Capabilities

<!-- Ninguna: la migración no introduce comportamiento nuevo del sistema. -->

### Modified Capabilities

- `frontend-ci`: el requisito "Los tests unitarios corren headless sin
  configuración adicional del proyecto" cambia de aprovisionar Chrome
  headless a ejecutar la suite en un solo proceso Node (Vitest + `jsdom`),
  sin browser ni variables de entorno de Chrome.

## Impact

- `frontend/angular.json`, `frontend/package.json`, `frontend/pnpm-lock.yaml`,
  `frontend/tsconfig.spec.json` y los 44 archivos `*.spec.ts` bajo
  `frontend/src/`.
- `.github/workflows/frontend-ci.yml` (paso de Chrome y comando de tests).
- Sin cambios en el backend, en la API REST ni en el comportamiento de la
  aplicación; los tests E2E de Playwright (`e2e/`) no se tocan.
