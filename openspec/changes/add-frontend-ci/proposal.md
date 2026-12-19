# Proposal

## Why

El repo solo tiene CI para el backend (`.github/workflows/backend-ci.yml`): el
frontend (lint, format, 229 tests unitarios y build de producción) no tiene
ninguna red de seguridad automática y esos chequeos solo corren cuando alguien
los lanza a mano. Es el hallazgo 15 del informe de revisión del 2026-12-18
(`revisiones/2026-12-18-informe-revision.md`) y quedó explícitamente fuera de
alcance del change `add-testcontainers-and-ci` del 2026-12-17. La suite está
verificada en verde localmente (229 tests, lint y format:check en verde el
2026-12-19), de modo que añadir el workflow es de riesgo bajo.

## What Changes

- Añadir `.github/workflows/frontend-ci.yml` (GitHub Actions): job único en
  `ubuntu-latest` con `working-directory: frontend`, disparado en push a `main`
  y pull requests, con `concurrency` + `cancel-in-progress` (mismo patrón que
  `backend-ci.yml`).
- Pasos del job: checkout; pnpm resuelto desde el campo `packageManager` de
  `frontend/package.json`; Node 24 con caché de pnpm; descarga de Chrome vía
  `browser-actions/setup-chrome@v2` (su ruta se expone en el output
  `chrome-path`); `pnpm install --frozen-lockfile`; `pnpm lint`;
  `pnpm format:check`; `pnpm test --watch=false --browsers=ChromeHeadlessNoSandbox`
  con `CHROME_BIN` apuntando al browser descargado; `pnpm build` (build de
  producción con `fileReplacements`).
- **Sin cambios en archivos del proyecto**: no se crea `karma.conf`, no se toca
  `angular.json` ni `package.json`. El browser se cablea vía `CHROME_BIN` y la
  ejecución headless usa el launcher integrado `ChromeHeadlessNoSandbox` del
  builder `@angular/build:karma` vía el flag de CLI `--browsers` (el default del
  builder es `Chrome` *headed*, que exige display; verificado localmente el
  2026-12-19: 229 tests en verde).
- Coste: repo privado, free tier de 2.000 min/mes; run estimado de ~3–5 min con
  caché (comparable al backend), holgadamente dentro de la cuota.

## Capabilities

### New Capabilities

- `frontend-ci`: contrato de verificación continua del frontend — qué quality
  gates (lint, format, tests unitarios, build) ejecuta CI en cada push/PR y
  cómo se aprovisiona el entorno de ejecución (Node, pnpm, browser) sin
  configuración adicional en el proyecto.

### Modified Capabilities

(ninguna: `frontend` gobierna el comportamiento de la aplicación web y
`backend-testing` la verificación del backend; ninguno de los dos cambia sus
requisitos.)

## Impact

- **Repo**: nuevo `.github/workflows/frontend-ci.yml`; ningún otro archivo se
  modifica (ni configuración de test, ni scripts de `package.json`).
- **GitHub**: cada push a `main` y cada PR consume ~3–5 min de la cuota
  gratuita (multiplicador 1x); mitigaciones ya incorporadas (caché de pnpm,
  `cancel-in-progress`).
- **Fuera de alcance**: filtro por rutas (`paths: frontend/**`) — no se adopta
  para mantener paridad con `backend-ci.yml` y evitar el problema de checks
  requeridos que no reportan; status checks requeridos en las reglas de
  branch; jobs de despliegue; cambios en la configuración de Karma o del
  builder de test.