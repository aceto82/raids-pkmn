# Proposal

## Why

El hallazgo F2 del informe de revisión consolidado (2026-12-16) sigue vigente y se verificó contra el código actual: `auth.interceptor.ts` intercepta el 401, redirige al login del backend y **entrega el `HttpErrorResponse` por el canal de éxito** (`return of(error as HttpEvent<unknown>)`). Los llamadores no pueden distinguir error de éxito: en `gym.component.publish()` un 401 dispara el `next` y navega a `/raids` como si la raid se hubiera publicado (además deja `publishing` colgado en `true`), y en `raids.component` un 401 en confirmar asistencia reemplazaría la raid de la lista por el objeto de error. El test del interceptor (`auth.interceptor.spec.ts`) codiza además el comportamiento roto: asevera que el error llega como valor de éxito.

Todos los llamadores ya tienen handlers de error diseñados para este caso (rollback de updates optimistas, estados de error, mensajes); el fix hace que el 401 les llegue por el canal correcto.

El ítem "relacionado" del informe se incluye en este change: `RaidRealtimeService` abre el EventSource en el constructor (a nivel de `AppComponent`, para todo visitante) y, si la conexión al stream falla por un error HTTP (p. ej. sesión caducada), el EventSource cierra sin reintento automático y el stream queda muerto hasta recargar la página — el `onerror` solo marca `isConnected = false`. El spec "Notificaciones de raids nuevas en tiempo real" ya exige *mantener* la conexión desde que el usuario inicia sesión; la reconexión con backoff hace operativo ese "mantener".

## What Changes

- `frontend/src/app/service/auth.interceptor.ts`: en la rama 401, `return of(error as HttpEvent<unknown>)` → `return throwError(() => error)` (la redirección al login se mantiene; el error pasa al canal de error del llamador). Limpieza de imports que quedan sin uso (`of`, `HttpEvent` si procede).
- `frontend/src/app/service/auth.interceptor.spec.ts`: actualizar el test del 401 — el error debe propagarse por el canal de error (no como valor de éxito) y la redirección debe seguir capturándose; usar un objeto de error realista (`HttpErrorResponse` o `{ status: 401 }`) en lugar de `new HttpResponse({ status: 401 })`.
- `frontend/src/app/service/raid-realtime.service.ts`: reconexión del stream SSE con backoff acotado cuando la conexión muere por error HTTP (`readyState === CLOSED`): reintento con intervalo creciente y tope, reset al abrir con éxito, guards contra `ngOnDestroy` y contra conexiones duplicadas. Los errores de red (reintento interno del EventSource, `readyState === CONNECTING`) los gestiona el propio EventSource sin interferencia.
- `frontend/src/app/service/raid-realtime.service.spec.ts`: tests de reconexión (mock de EventSource + fake timers): reintento en CLOSED, sin reintento en CONNECTING, tope del backoff, sin reintentos tras destroy.

**Fuera de alcance** (decidido en explore): el hook de tests `setNavigateToLogin` (global mutable) se mantiene como está — funciona, está documentado y los tests lo fijan en cada `beforeEach`; refactorizarlo a DI es desproporcionado. Indicador de estado de conexión en la UI (`isConnected` hoy no se consume visualmente) — posible follow-up aparte.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`:
  - "Autenticación fina":scenario nuevo — el error 401 se propaga al canal de error del llamador (la redirección al login no lo enmascara como valor de éxito).
  - "Notificaciones de raids nuevas en tiempo real": scenario nuevo — restablecimiento de la conexión del stream SSE tras un error de conexión, con reintentos acotados y sin recargar la página.

## Impact

- **Código**: `auth.interceptor.ts`, `raid-realtime.service.ts` (+ sus dos spec files de test).
- **Specs**: `frontend` (dos scenarios nuevos en requisitos existentes).
- **Backend**: sin cambios.
- **Tests/CI**: suite del frontend en verde; `pnpm lint` y `pnpm format:check` verdes (regla de AGENTS.md). Sin cambios de build.
