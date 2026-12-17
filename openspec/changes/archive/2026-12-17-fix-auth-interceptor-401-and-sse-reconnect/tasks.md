# Tasks

## 1. Interceptor de autenticación (propagación del 401)

- [x] 1.1 En `frontend/src/app/service/auth.interceptor.ts`, cambiar la rama 401 de `return of(error as HttpEvent<unknown>)` a `return throwError(() => error)` (la redirección al login se mantiene); limpiar los imports que queden sin uso (`of`, `HttpEvent` si procede). Verificación: `pnpm build` compila y `pnpm lint` sin errores.
- [x] 1.2 Actualizar `frontend/src/app/service/auth.interceptor.spec.ts`: el test del 401 debe aseverar que el error se propaga por el canal de error (mismo objeto de error, no valor de éxito) y que la URL de login se captura; usar un objeto de error realista (`{ status: 401 }` o `HttpErrorResponse`) en lugar de `new HttpResponse({ status: 401 })`. Verificación: el spec del interceptor pasa en verde.

## 2. Reconexión del stream SSE con backoff

- [x] 2.1 En `frontend/src/app/service/raid-realtime.service.ts`, añadir reconexión con backoff acotado en `onerror` solo cuando `readyState === EventSource.CLOSED` (inicial 2 s, factor ×2, tope 30 s, reset en `onopen` con éxito); cerrar la source anterior antes de recrearla; cancelar el reintento pendiente en `ngOnDestroy`; `connect()` idempotente (design D3). No intervenir cuando `readyState === CONNECTING` (el EventSource reintenta solo). Verificación: compila y los tests existentes del servicio pasan.
- [x] 2.2 Ampliar `frontend/src/app/service/raid-realtime.service.spec.ts` con tests de reconexión (mock de EventSource + fake timers): reintento programado cuando la source muere en CLOSED, sin intervención en CONNECTING, tope del backoff alcanzado, y sin reintentos tras `ngOnDestroy`. Verificación: los nuevos tests pasan.

## 3. Verificación general

- [x] 3.1 Ejecutar la suite completa del frontend (`pnpm test`) y `pnpm lint` + `pnpm format:check` (regla de AGENTS.md antes de commitear cambios del frontend). Verificación: todo en verde.
