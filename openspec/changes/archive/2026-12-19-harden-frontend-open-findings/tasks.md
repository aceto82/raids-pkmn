# Tasks: harden-frontend-open-findings

## 1. Consistencia (sin cambio de comportamiento)

- [x] 1.1 `gym.component.ts`: pasar las inyecciones (`fb`, `gymSelection`, `levelService`, `formatService`, `clipboard`, `router`, …) a `private readonly`; verificar que la plantilla no las use directamente y, si lo hiciera, dejar públicas solo esas y documentar el motivo.
- [x] 1.2 Externalizar styles/template de `pokemon-search` y `header` a archivos `.html`/`.scss` (`styleUrl`/`templateUrl`), sin cambios visuales.
- [x] 1.3 Eliminar los casts `as` innecesarios sobre recursos `httpResource` ya tipados (`gyms.component` ~L177, `raids.component` ~L101, y auditar `raid-card`), usando el tipado/narrowing de `httpResource<T>` (`hasValue()`/`value()`).
- [x] 1.4 `gyms.component`: mover `@HostListener('document:keydown')` al objeto `host` del decorador (`host: { '(document:keydown)': '...' }`).
- [x] 1.5 Crear `AuthNavigationService` (`providedIn: 'root'`, método `goToLogin()`) extrayendo `navigateToLogin`/`defaultNavigateToLogin`/`getLoginUrl` de `auth.interceptor.ts`; el interceptor inyecta el servicio; actualizar `auth.interceptor.spec.ts` para proveer un spy en lugar de sustituir funciones de módulo.

## 2. Tiempo real (cambian specs)

- [x] 2.1 `raid-realtime.service.ts`: ante `readyState === CLOSED`, sonda única `fetch` a la URL del stream con `credentials: 'include'` y `AbortSignal.timeout(5000)` (design D2): 401 → cerrar sin reintento y redirigir al login vía `AuthNavigationService`; 200 → abortar la sonda y backoff acotado; otro estado/error → backoff acotado actual. Actualizar `raid-realtime.service.spec.ts` (casos 401, 200, 503, timeout de sonda).
- [x] 2.2 `raids.component.ts`: listener `visibilitychange` (design D1) — oculto: `clearInterval` del sondeo; visible: `reload()` + reinicio del `setInterval`; gestión con la `Subscription` existente (`ngOnDestroy` cancela).
- [x] 2.3 `gym.component.ts`: `generate()` con formulario inválido → `markAllAsTouched()` antes de retornar (design D5).
- [x] 2.4 Tests de componente/servicio para 2.1–2.3 (pausa de sondeo, resincronización al volver, salida ante 401, feedback de validación) en verde.

## 3. Configuración de build

- [x] 3.1 `tsconfig.json`: retirar `experimentalDecorators` y `useDefineForClassFields` (design D6); ejecutar `pnpm build` + suite completa + `pnpm lint`; si algo falla, restaurar únicamente el flag afectado y documentarlo en `design.md`.

## 4. Verificación

- [x] 4.1 `pnpm format:check`, `pnpm lint` y `pnpm test` en verde (regla de AGENTS.md antes de commitear).
- [x] 4.2 Smoke manual: pantalla `/raids` (sondeo y SSE funcionando); pestaña en segundo plano (sin peticiones de sondeo en DevTools y resincronización al volver); formulario inválido (errores visibles al pulsar "Generar formato"); sesión caducada (stream 401 → redirección al login de Keycloak).