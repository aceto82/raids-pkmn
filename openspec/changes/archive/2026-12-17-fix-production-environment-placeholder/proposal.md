# Proposal

## Why

El hallazgo F1 del informe de revisión consolidado (2026-12-16) sigue vigente y se verificó contra el código actual: el build de producción hornea URLs de localhost. `angular.json` no define `fileReplacements` en la configuración `production`, nadie importa `environment.prod.ts` (código muerto) y los 7 consumidores del environment (servicios, interceptor de login, logout y EventSource SSE) reciben `environment.ts` con `http://localhost:8080`/`http://localhost:4200`. Verificado en el bundle generado: `dist/.../browser/*.js` contiene ambas URLs. El build compila, pero el artefacto sería inutilizable en un servidor real y el fallo sería silencioso.

No existe todavía un servidor de producción (no hay spec `deployment` activa, `deploy.sh` fue renombrado a `dev.sh` y este declara explícitamente que no despliega artefactos de producción). Por tanto el objetivo de este change no es una configuración de producción completa, sino eliminar la trampa silenciosa: el build de producción debe usar su propio environment, con valores **placeholder explícitos y documentados** que indiquen qué completar cuando exista servidor.

## What Changes

- `frontend/angular.json`: añadir `fileReplacements` en la configuración `production` para reemplazar `src/environments/environment.ts` por `src/environments/environment.prod.ts` (el build de producción pasa a usar realmente su propio environment).
- `frontend/src/environments/environment.prod.ts`: reescribir como placeholder explícito de producción — `production: true`, `backendUrl: ''` (rutas relativas, topología same-origin con reverse proxy) y `frontendUrl: ''` (origen absoluto del frontend), con comentario que documenta qué completar al desplegar (orígenes absolutos y su registro en `app.security.allowed-origins` del backend, que valida `ReturnUrlFilter`).
- Sin cambios de backend ni del flujo de desarrollo (`environment.ts` y `dev.sh` quedan intactos).

**Fuera de alcance** (cuando exista servidor de producción): reverse proxy/nginx, script de despliegue, docker de producción y los orígenes reales en la configuración del backend.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: nuevo requisito — el build de producción debe usar su propia configuración de environment (placeholder explícito), y el artefacto de producción no debe incluir URLs de desarrollo (localhost) horneadas.

## Impact

- **Código**: `frontend/angular.json` (configuración `production`), `frontend/src/environments/environment.prod.ts` (reescritura como placeholder).
- **Specs**: `frontend` (requisito nuevo).
- **Backend**: sin cambios.
- **Tests/CI**: el build de producción (`pnpm build`) debe seguir pasando; la verificación del requisito se puede hacer inspeccionando el bundle generado (ausencia de `localhost` en el JS de producción).
