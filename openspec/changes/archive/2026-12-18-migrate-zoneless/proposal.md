# Proposal

## Why

La aplicación es signals-first (señales en todo el estado, cero `NgZone`, cero `ChangeDetectorRef`, cero async pipe en templates), pero sigue corriendo sobre zone.js (`provideZoneChangeDetection` en `app.config.ts:11` y `zone.js` en los polyfills de `angular.json`). Angular 22 soporta `provideZonelessChangeDetection()` de forma estable, y la best practice actual para una app signals-first es migrar: mejora la performance (menos ciclos de detección de cambios por tick) y elimina una dependencia que ya no aporta valor. Además hay una divergencia interna: `pokemon-search.component.spec.ts:51` ya usa `provideZonelessChangeDetection()` en sus tests, mientras la app de producción corre con zone.

Este hallazgo surge del informe de revisión consolidado (`revisiones/2026-12-16-informe-revision-consolidado.md`, Hallazgos importantes → Frontend, punto 2).

## What Changes

- Reemplazar `provideZoneChangeDetection({ eventCoalescing: true })` por `provideZonelessChangeDetection()` en `src/app/app.config.ts`.
- Quitar `zone.js` de los polyfills en `angular.json` (configuración de build y de test).
- Quitar la dependencia `zone.js` de `package.json` y reinstalar lockfile.
- Alinear los specs de componentes: eliminar el `provideZonelessChangeDetection()` redundante de `pokemon-search.component.spec.ts` (pasará a heredar la config real de la app) y verificar que el resto de specs sigan en verde con la config zoneless.
- Verificación manual/E2E de que ningún flujo depende de los parches de zone: timers (`gyms.component.ts` debounce de búsqueda, `raids.component.ts` polling de 60 s, `raid-realtime.service.ts` reconnect y batch de eventos SSE), EventSource, intercepción HTTP y navegación. Todos mutan señales, por lo que la detección de cambios se dispara por notificación de señal; no se espera código de producción modificado salvo la config.

No hay cambios de comportamiento observables para el usuario: es una migración de infraestructura de change detection.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. La migración no cambia ningún requisito a nivel de spec: el comportamiento de la UI (listados, formulario, SSE, autenticación, tema) es idéntico. Es un refactor interno de performance/configuración, por lo que el change opta explícitamente fuera de specs (`skip_specs: true` en `.openspec.yaml`).

## Impact

- **Código afectado**: `frontend/src/app/app.config.ts` (1 línea), `frontend/angular.json` (polyfills de build y test), `frontend/package.json` (dependencia), `frontend/pnpm-lock.yaml`, `frontend/src/app/component/pokemon-search/pokemon-search.component.spec.ts`.
- **Dependencias**: se elimina `zone.js` (~0.15.0) del bundle; leve reducción de peso inicial.
- **Riesgo**: bajo. La app entera es reactiva vía señales y los callbacks asíncronos (timers, EventSource) mutan estado en señales; no hay código que dependa de `NgZone.run` ni de librerías que requieran los parches de zone.
- **Sin impacto en backend, API ni infraestructura.**