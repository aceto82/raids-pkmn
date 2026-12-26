# Design

## Context

Ver `proposal.md` (Why). Estado actual verificado en el repo:

- `frontend/angular.json`: target `test` con builder `@angular/build:karma`
  (assets/styles de `public` y fuentes; sin `karma.conf` propio).
- `frontend/package.json`: `karma`, `karma-chrome-launcher`,
  `karma-coverage`, `karma-jasmine`, `karma-jasmine-html-reporter`,
  `@types/jasmine`; script `test` = `ng test`.
- 44 archivos `*.spec.ts`: 35 usan `TestBed`, 17 usan APIs Jasmine
  (`jasmine.createSpy`, `jasmine.clock`, `fakeAsync`/`tick`).
- `frontend/tsconfig.spec.json`: `types: ["jasmine"]`.
- `.github/workflows/frontend-ci.yml`: paso `setup-chrome`, env
  `CHROME_BIN` y `pnpm test --watch=false --browsers=ChromeHeadlessNoSandbox`.
- Angular 22 (`@angular/build` instalado) ya incluye el builder
  `@angular/build:unit-test`, que corre sobre Vitest (`vitest ^4 || ^5`) y
  usa `happy-dom` si está instalado, si no `jsdom`, sin plugins externos.

## Goals / Non-Goals

**Goals:**

- Ejecutar la suite completa con Vitest + `jsdom` vía el builder oficial,
  conservando el contrato `pnpm test` y la semántica de cada test.
- CI sin browser: un solo proceso Node, sin `setup-chrome` ni `CHROME_BIN`.
- Retirar todas las dependencias de Karma/Jasmine del proyecto.

**Non-Goals:**

- Cambios en código de producción, en la API REST o en los tests E2E
  (Playwright en `e2e/`).
- Introducir un gate de coverage (hoy no hay ninguno activo).
- Adoptar Testing Library ni reescribir los specs más allá de la migración
  de API de aserciones/spies/timers.

## Decisions

### 1. Builder `@angular/build:unit-test` en vez de Vitest directo o Analog

El builder oficial reutiliza la configuración de build de Angular (tsconfig,
styles, assets) y mantiene `ng test` como entry point, así `pnpm test` y el
gate de CI no cambian de nombre. Alternativas descartadas: Vitest directo con
`@analogjs/vite-plugin-angular` (más piezas a mantener, configuración de Vite
duplicada) y modo browser de Vitest con Playwright (sigue exigiendo browser
en CI, que es lo que se quiere eliminar).

### 2. Entorno `jsdom`

`jsdom` es el DOM emulado más completo y cercano al navegador; mejor
compatibilidad esperada con Angular Material y Leaflet que `happy-dom`.
Alternativas: `happy-dom` (más rápido, pero implementa peor algunas APIs que
Leaflet y Material esperan) y browser real (descartado por decisión de
alcance: CI sin browser).

### 3. Porting mecánico de APIs Jasmine → Vitest

`describe`/`it`/`expect` son compatibles tal cual. Solo se traduce la capa de
spies y timers:

| Jasmine | Vitest |
| --- | --- |
| `jasmine.createSpy('x')` | `vi.fn()` |
| `jasmine.createSpy().and.returnValue(v)` | `vi.fn().mockReturnValue(v)` |
| `jasmine.clock().install()` / `.tick(ms)` / `.uninstall()` | `vi.useFakeTimers()` / `vi.advanceTimersByTime(ms)` / `vi.useRealTimers()` |
| `fakeAsync` + `tick()` de `@angular/core/testing` | `vi.useFakeTimers()` + `vi.advanceTimersByTime()` (o `await` real donde el test ya era asíncrono) |

Los tipos `jasmine.Spy` pasan a `Mock` de Vitest (`vi.Mock`) o a tipos
estructurales cuando el spy solo se usa como dependencia inyectada. No se
cambian las expectativas ni el código bajo test.

### 4. `tsconfig.spec.json` sin `types: ["jasmine"]`

Con Vitest, los globales (`describe`, `it`, `expect`, `vi`) se resuelven vía
el types de Vitest que el builder declara; mantener `jasmine` reintroduciría
tipos que ya no existen en runtime.

### 5. CI: un solo comando `pnpm test --watch=false`

Se eliminan el paso `setup-chrome`, el env `CHROME_BIN` y el flag
`--browsers`. La ejecución supervisada (una sola pasada, exit code) se
conserva, ahora garantizada por el builder en vez de por el launcher.

## Risks / Trade-offs

- [Specs de Leaflet bajo `jsdom` (DOM sin layout real)] → Mitigación: se
  portan primero los specs sin DOM pesado para validar el setup; si un spec
  de mapa falla por APIs no implementadas en `jsdom`, se mockea Leaflet en el
  spec en vez de cambiar de entorno.
- [`jasmine.clock` con reconexiones SSE (`raid-realtime.service.spec.ts`)]
  → Mitigación: portar con `vi.useFakeTimers()` y verificar que los delays de
  reconexión se simulen con `advanceTimersByTime`; es el spec más sensible a
  la migración de timers.
- [Diferencias sutiles de `expect` entre Jasmine y Vitest (matchers,
  aserciones de Promises)] → Mitigación: la suite completa debe quedar verde
  antes de retirar las dependencias de Karma; no se acepta "verde por
  excepción" de specs.
- [Retirar Karma antes de validar] → Mitigación: orden de trabajo — builder
  y porting primero, suite verde, y recién después la poda de dependencias y
  el cambio de CI (ver Migration Plan).

## Migration Plan

1. Instalar `vitest` + `jsdom`; cambiar el builder de `test` a
   `@angular/build:unit-test` (conservando `tsConfig`, `assets` y `styles`).
2. Portar los 44 specs en tandas (utils/servicios → stores → componentes →
   Leaflet/SSE), ajustando `tsconfig.spec.json`.
3. Validar localmente: `pnpm test --watch=false` verde, `pnpm lint` y
   `pnpm format:check` en verde.
4. Podar dependencias de Karma/Jasmine y regenerar el lockfile.
5. Simplificar `.github/workflows/frontend-ci.yml` y validar el workflow en
   un push/PR.

Rollback: la migración es un único cambio reversible con `git revert`; hasta
el paso 4 el builder de Karma sigue disponible en el historial y las
dependencias se conservan en el lockfile previo.
