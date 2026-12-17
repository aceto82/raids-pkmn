# Design

## Context

Ver proposal.md — Why (F2 del informe 2026-12-16, verificado vigente contra el código). Dos piezas acopladas por el manejo del 401:

- `auth.interceptor.ts`: rama 401 → `navigateToLogin(getLoginUrl())` + `return of(error as HttpEvent<unknown>)` (el error sale por el canal de éxito). Todos los llamadores verificados usan la forma `subscribe({ next, error })` con handlers reales (rollback de updates optimistas en `raids.component`, `publishing` + mensaje en `gym.component`, estados de error en listados).
- `raid-realtime.service.ts`: EventSource abierto en el constructor (servicio proveído a nivel de `AppComponent`); `onerror` solo hace `isConnected.set(false)`. Un error HTTP (401 por sesión caducada/no existente) cierra el EventSource **sin** reintento automático (el EventSource solo reintenta errores de red); el stream queda muerto hasta recargar la página. El spec ya exige "mantener" la conexión desde el inicio de sesión; la resincronización post-reconexión ya está implementada (`resync` en `onopen` tras la apertura inicial).

## Goals / Non-Goals

**Goals**

- El 401 redirige al login Y se propaga al canal de error del llamador (una sola vez, sin efectos duplicados).
- El stream SSE se restablece solo tras un error de conexión, con carga acotada, sin recargar la página.
- Tests que verifiquen ambos comportamientos (el test actual del interceptor codifica el bug y debe actualizarse).

**Non-Goals**

- Refactorizar el hook de tests `setNavigateToLogin` (se mantiene; decisión D4).
- Indicador visual del estado de conexión en la UI (`isConnected` no se consume visualmente hoy; posible follow-up).
- Cambios de backend (el endpoint SSE y el flujo de login no cambian).

## Decisions

### D1. `throwError(() => error)` en la rama 401

Sustituir `return of(error as HttpEvent<unknown>)` por `return throwError(() => error)`. La redirección (`navigateToLogin`) se mantiene tal cual. Forma lazy `() => error` (la recomendada por RxJS; `throwError(error)` inmediato está deprecado). Limpieza de imports que quedan sin uso (`of`, `HttpEvent`).

Alternativas consideradas y descartadas: envolver el error en un tipo propio del dominio (añade fricción a los handlers existentes, que ya manejan `unknown`/`HttpErrorResponse`); suprimir la redirección y dejar que cada llamador decida (rompe el requisito "Autenticación fina").

### D2. Tests del interceptor: propagación + redirección

Actualizar `auth.interceptor.spec.ts`: el test del 401 asevera que el error se propaga por el canal de error (`firstValueFrom` rechaza con el mismo objeto de error) Y que la URL de login se captura. El objeto de error pasa a ser realista (`{ status: 401 }` o `HttpErrorResponse`) en lugar de `new HttpResponse({ status: 401 })` (el interceptor solo lee `.status`; cualquier forma funciona, pero el test debe representar lo que llega en producción).

### D3. Reconexión SSE con backoff acotado y guarda por `readyState`

En `onerror`: **solo** si `this.source?.readyState === EventSource.CLOSED` (fallo a nivel HTTP —el EventSource no lo reintenta—) se programa un reintento con backoff exponencial: inicial 2 s, factor ×2, tope 30 s; el backoff se resetea al valor inicial en cada `onopen` con éxito. Si `readyState === CONNECTING` (error de red, el EventSource reintenta solo), no se interviene — evita doble reintento y conexiones duplicadas.

Guards: cerrar la source anterior antes de recrearla; cancelar el reintento pendiente en `ngOnDestroy`; `connect()` idempotente (no crear una segunda conexión si ya hay una viva).

Por qué funciona para el 401: `onerror` de EventSource no expone el código HTTP, así que no se puede distinguir 401 de otra caída; el backoff con tope deja como máximo ~1 request/30 s por pestaña muerta, y un visitante sin sesión es redirigido al login por el interceptor HTTP en segundos (el bucle de reintento muere con la navegación). Con sesión recuperada (p. ej. re-login en otra pestaña), el stream revive sin recarga.

Alternativas consideradas y descartadas: (a) gatear la conexión esperando señal de sesión — el frontend no tiene señal de sesión barata y el intento 401 inicial es inocuo; (b) no reintentar (statu quo) — el stream muere hasta recarga; (c) reintento sin guarda por `readyState` — interferiría con el reintento interno del EventSource en errores de red.

### D4. El hook `setNavigateToLogin` se mantiene

Decisión de alcance acordada en explore: el hook global mutable funciona, está documentado y los tests lo fijan en cada `beforeEach`; refactorizar a DI para un interceptor funcional es desproporcionado para este cambio. Queda registrado como deuda conocida menor.

## Risks / Trade-offs

- [Bucle de reintentos contra 401 persistente] → backoff con tope (30 s) + la redirección del interceptor HTTP saca al visitante sin sesión de la página en segundos.
- [Conexiones SSE duplicadas tras reconexión] → cerrar la source anterior antes de recrear + guarda de idempotencia en `connect()`.
- [Timers pendientes tras destruir el servicio] → cancelar el reintento en `ngOnDestroy` (patrón ya usado con `batchTimer`).
- [Tests de reconexión frágiles si mockean mal EventSource] → mock explícito de `readyState` + fake timers; cubrir CLOSED, CONNECTING, tope y destroy.

## Migration Plan

No aplica: cambio solo de frontend, sin datos ni contratos de API. Rollback = revert del commit.

## Open Questions

(ninguna)
