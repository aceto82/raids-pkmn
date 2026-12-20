# Design: harden-frontend-open-findings

## Contexto

Tres grupos de trabajo sobre el frontend (verificado contra el código a 2026-12-19):

- **Tiempo real**: sondeo de 60 s en `raids.component` sin Page Visibility (hallazgo 16); stream SSE con backoff infinito ante 401 y sin redirección a login (17); `generate()` silencioso con formulario inválido (24).
- **Consistencia**: convenciones ya codificadas en `AGENTS.md` (inyecciones públicas en `GymComponent`, styles inline, casts `as`, `@HostListener` de documento, `navigateToLogin` mutable a nivel de módulo).
- **Build**: flags legacy en `tsconfig.json` (21).

Restricciones: sin cambios en la API REST ni en los contratos; los comportamientos ya especificados (backoff acotado para errores no-401, indicador de conexión, resincronización del stream, validación del formulario) se conservan.

## Decisiones

### D1 — Pausa del sondeo vía Page Visibility (`raids.component`)

Se añade un listener de `visibilitychange` (gestionado con la `Subscription` existente, cancelada en `ngOnDestroy`):

- Pestaña oculta (`document.hidden === true`): `clearInterval(refreshTimer)` y timer a `null`.
- Pestaña visible de nuevo: `reload()` (resincronización) y reinicio del `setInterval` de 60 s.

La resincronización al volver no duplica entradas: `reload()` pasa por `httpResource.reload()` y el effect existente reemplaza la colección con `raidListStore.setCollection(...)` (sustitución, no añadido).

**Alternativas consideradas**:
- *(a)* Guard dentro del callback (`if (document.hidden) return`): rechazada — el temporizador sigue despertando en segundo plano y los navegadores throttlean `setInterval` de forma impredecible.
- *(b)* Confiar solo en la resincronización del stream SSE al volver: rechazada — el stream puede estar caído (existe el indicador de conexión precisamente para eso); el sondeo es la vía de respaldo.

### D2 — Salida del stream ante 401 mediante sonda única (`raid-realtime.service`)

`EventSource` no expone el código de estado HTTP: un 401 llega como `onerror` con `readyState === CLOSED`, indistinguible de otros errores que cierran la conexión (503, 404…). Por eso el servicio no puede decidir hoy "401 → login".

Diseño: cuando `readyState === CLOSED` (antes de `scheduleReconnect()` directamente), se lanza una **sonda única** `fetch(streamUrl, { credentials: 'include', signal: AbortSignal.timeout(5_000) })`:

- **401** → cerrar la conexión, **sin** programar reintento, y redirigir al login vía `AuthNavigationService` (D4).
- **200** → abortar la sonda de inmediato (la respuesta de stream se descarta) y seguir con el backoff acotado actual.
- **Otro estado o error de red** → backoff acotado actual (comportamiento intacto).

La sonda usa la propia URL del stream: responde exactamente a "¿el endpoint del stream rechaza la sesión?" sin necesita un endpoint nuevo en el backend. El timeout corto (5 s) evita bloquear la reconexión en una sonda colgada; ante timeout se aplica el backoff.

**Alternativas consideradas**:
- *(a)* Endpoint dedicado `/api/v1/session` para comprobar sesión: rechazada — cambio de backend y salto extra; YAGNI.
- *(b)* Migrar el stream a `fetch` + `ReadableStream` (control total del status): rechazada — reescritura grande que arriesga el parseo de eventos, la resincronización y el indicador ya especificados y testeados.

### D3 — Se mantiene la conexión eager (sin detección de sesión)

`RaidRealtimeService` sigue llamando a `connect()` en su constructor (nivel app, `AppComponent`). Con D2, un visitante anónimo recibe 401 del stream → sonda → redirección al login: **mismo destino** que la redirección del interceptor ante 401, sin bucle infinito. El frontend no tiene estado de sesión/usuario; detectarlo exigiría un endpoint nuevo o un salto extra.

**Residual aceptado**: una carrera entre dos redirecciones (interceptor y sonda del stream) es posible cuando la sesión caduca; ambas van al mismo login de Keycloak y son inocuas.

### D4 — `AuthNavigationService` (InjectionToken) — resuelve el hallazgo 22

Se extraen `navigateToLogin`, `defaultNavigateToLogin` y `getLoginUrl` de `auth.interceptor.ts` (hoy variables mutables a nivel de módulo, intercambiadas solo en tests) a un servicio inyectable `AuthNavigationService` con `goToLogin()`, `providedIn: 'root'`.

- `auth.interceptor` inyecta el servicio en lugar de leer la variable de módulo.
- `raid-realtime.service` lo inyecta para la redirección de D2.
- Tests: se provee un spy (`{ provide: AuthNavigationService, useValue }`) en lugar de sustituir funciones de módulo; se actualizan `auth.interceptor.spec.ts` y `raid-realtime.service.spec.ts`.

### D5 — `generate()` con `markAllAsTouched()` (hallazgo 24)

En `gym.component`, si el formulario es inválido, `generate()` llama a `markAllAsTouched()` antes de retornar (sin UI ni mensajes nuevos). Alinea la implementación con el requisito existente "Formulario de la raid" ("un valor inválido SHALL impedir generar el texto y mostrar un mensaje de error junto al campo"): hoy los errores solo aparecen tras tocar cada campo, así que pulsar "Generar formato" con el formulario inválido no muestra nada. **Sin delta de spec.**

### D6 — Flags legacy de `tsconfig.json` (hallazgo 21)

Se retiran `experimentalDecorators: true` y `useDefineForClassFields: false`: Angular 22 con zoneless usa decoradores estándar y los stores/signals asumen la semántica moderna de campos de clase.

**Verificación obligatoria** (riesgo conocido): `pnpm build` + suite completa de tests + `pnpm lint`. Si algo se rompe, se restaura únicamente el flag que falle y se documenta aquí con el motivo. El riesgo principal (`useDefineForClassFields`) afecta a componentes que declaran campos sin inicializador y los asignan en el constructor; este codebase usa `inject()` en inicializadores de campo, patrón compatible con ambas semánticas.

## Riesgos

| Riesgo | Mitigación |
|---|---|
| Flags de `tsconfig` rompen el build (D6) | Verificación completa antes de aceptar; restauración selectiva documentada |
| Sonda del stream añade una petición por caída (D2) | Sonda única, timeout 5 s; solo ocurre en reconexiones |
| Listener de `visibilitychange` forgeteado | Gestión con la `Subscription` existente, cancelada en `ngOnDestroy` |