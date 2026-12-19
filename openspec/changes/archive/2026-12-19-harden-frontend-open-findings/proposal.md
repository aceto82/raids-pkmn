# Proposal: harden-frontend-open-findings

## Why

El informe de revisión del 2026-12-18 (`revisiones/2026-12-18-informe-revision.md`) deja hallazgos de frontend aún abiertos, verificados contra el código en tres grupos:

1. **Comportamiento en tiempo real**: el sondeo de respaldo de 60 s en `/raids` sigue pidiendo datos con la pestaña en segundo plano (ignora Page Visibility); el stream SSE reintenta con backoff indefinidamente ante un 401 (sesión caducada) sin redirigir nunca al login; y `generate()` del formulario retorna en silencio cuando el formulario es inválido, sin marcar los campos como tocados, aunque la spec `frontend` ya exige mostrar el error junto al campo ("Formulario de la raid").
2. **Consistencia** con las convenciones ahora codificadas en `AGENTS.md`: `GymComponent` inyecta todas sus dependencias públicas, `pokemon-search` y `header` mantienen styles/template inline, hay casts `as` innecesarios sobre `httpResource` ya tipados, `gyms.component` usa `@HostListener('document:keydown')` en lugar del objeto `host`, y `auth.interceptor` mantiene `navigateToLogin` como variable mutable a nivel de módulo.
3. **Configuración de build**: `tsconfig.json` conserva los flags legacy `experimentalDecorators` y `useDefineForClassFields` (hallazgo 21), innecesarios en Angular 22 pero con riesgo de build si se retiran sin verificación.

## What Changes

- **Tiempo real (cambian specs)**:
  - El sondeo de respaldo de 60 s de la lista de raids se pausa cuando la pestaña está oculta y se resincroniza con el servidor al volver a ser visible (**nuevo requisito**).
  - El stream SSE, ante un 401 (sesión caducada o inexistente), cierra la conexión y redirige al login de Keycloak en lugar de reintentar indefinidamente; los demás errores HTTP conservan el backoff acotado actual (**nuevo requisito**).
  - `generate()` con formulario inválido marca todos los campos como tocados para que los errores de validación sean visibles (alineación de la implementación con el requisito existente "Formulario de la raid"; **sin delta de spec**).
- **Consistencia (sin cambio de comportamiento)**:
  - Inyecciones de `GymComponent` a `private readonly` (patrón ya aplicado en `GymsComponent` y `RaidsComponent`).
  - Externalización de styles/template de `pokemon-search` y `header` a `.html`/`.scss`.
  - Eliminación de casts `as` innecesarios (`gyms.component`, `raids.component`, `raid-card`).
  - `@HostListener('document:keydown')` de `gyms.component` → objeto `host` del decorador.
  - `navigateToLogin` de `auth.interceptor` → `InjectionToken` (la redirección a login del stream 401 reutiliza el mismo mecanismo).
- **Configuración de build**: retiro de los flags legacy de `tsconfig.json` con verificación completa de build y tests; si algo se rompe, se documenta y se revierte el flag afectado.

## Capabilities

### Modified Capabilities
- `frontend`: dos requisitos nuevos —
  - *Pausa del sondeo de respaldo cuando la pestaña está oculta* (hallazgo 16).
  - *Salida del stream SSE ante sesión caducada* (hallazgo 17).

### New Capabilities

(ninguna)

### Removed Capabilities

(ninguna)

## Impact

- **Código afectado**: `frontend/src/app/component/raids/raids.component.ts` (sondeo), `service/raid-realtime.service.ts` (salida ante 401) y su spec, `component/gym/gym.component.ts` (inyecciones + `generate()`), `component/gyms/gyms.component.ts` (host + cast), `component/pokemon-search/*` y `component/header/*` (externalización), `service/auth.interceptor.ts` (InjectionToken) y su spec, `tsconfig.json`.
- **Sin cambios** en la API REST del backend, en los contratos JSON ni en los datos.
- **Riesgo acotado**: el retiro de los flags de `tsconfig` (21) es el único punto con riesgo de build; se verifica con `pnpm build` + suite completa antes de aceptar.