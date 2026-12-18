# Proposal

## Why

El punto 14 de los hallazgos importantes del frontend (informe 2026-12-16) fue atendido en su parte principal por el change `fix-auth-interceptor-401-and-sse-reconnect` (reconexión SSE con backoff + resync). Quedan tres residuos verificados contra el código actual de `raid-realtime.service.ts`:

1. El parsing de eventos usa `JSON.parse(...) as T` sin `try/catch` (~línea 132, en `listen()`): un evento malformado lanza una excepción no capturada dentro del listener y el evento se pierde en silencio (el stream sobrevive, pero el error queda sin registrar y el payload no se valida).
2. La suscripción `.onAction().subscribe()` del snackbar (~línea 162) nunca se desuscribe explícitamente. En la práctica no hay leak (Material completa el Subject `_onAction` al eliminarse el snackbar), pero es deuda de higiene que contradice el patrón explícito de limpieza del resto del servicio.
3. La señal `isConnected` no se consume visualmente en ninguna parte (el design del change anterior la listó como posible follow-up): un usuario con el stream muerto no tiene ninguna señal de que las raids nuevas no llegarán en tiempo real.

## What Changes

- **Hardening del parsing de eventos SSE**: envolver el `JSON.parse` de `listen()` en `try/catch`; ante un evento malformado, registrar un aviso y omitir ese evento sin afectar al stream ni a los demás eventos.
- **Limpieza de la suscripción `onAction()`**: gestionar el ciclo de vida de la suscripción del snackbar de forma explícita (patrón `takeUntilDestroyed`/`DestroyRef` o equivalente), sin cambiar el comportamiento observable.
- **Indicador visual del estado de conexión**: mostrar un indicador en el header cuando la conexión al stream esté caída (solo tras haber estado conectada, para evitar parpadeo en la carga inicial), con tooltip que explique que se está reintentando la reconexión. Se apoya en la señal `isConnected` existente.
- Sin cambios de backend ni de API. Sin breaking changes.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: se añaden dos requisitos con comportamiento observable nuevo:
  - Tolerancia a eventos malformados del stream de eventos (omitir + registrar, sin romper el stream).
  - Indicación visual al usuario cuando la conexión al stream de eventos no está activa.
  
  La limpieza de la suscripción `onAction()` es detalle de implementación (no cambia comportamiento observable) y no requiere requisito de spec; se cubre en tasks.

## Impact

- **Código**: `frontend/src/app/service/raid-realtime.service.ts` (parsing, `onAction`, exposición del estado si hace falta); `frontend/src/app/component/header/header.component.ts` (indicador).
- **Specs**: delta sobre la capability `frontend` (dos requisitos añadidos).
- **Dependencias/APIs**: ninguna. No hay cambios de backend, contrato ni datos.
- **Tests**: ampliar `raid-realtime.service.spec.ts` (evento malformado) y añadir cobertura del indicador en el header.
