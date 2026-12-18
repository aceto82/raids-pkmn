# Tasks

## 1. Parsing tolerante de eventos SSE

- [x] 1.1 En `frontend/src/app/service/raid-realtime.service.ts`, envolver el `JSON.parse` de `listen()` en `try/catch`: ante un payload inválido, registrar `console.warn` con el nombre del evento y el error, y omitir el evento sin emitir en `events` (el stream y los demás eventos siguen su curso). Verificación: tests en `raid-realtime.service.spec.ts` — un evento con datos no-JSON no se emite, no lanza, genera un aviso y un evento válido posterior se procesa con normalidad.

## 2. Limpieza explícita de la suscripción onAction()

- [x] 2.1 Inyectar `DestroyRef` en `RaidRealtimeService` y aplicar `takeUntilDestroyed(this.destroyRef)` a la suscripción `.onAction()` del snackbar (design D3), sin cambiar el comportamiento observable. Verificación: los tests existentes del servicio pasan y el flujo de notificación (snackbar → navegar a `/raids` al pulsar la acción) sigue cubierto.

## 3. Indicador visual del estado de conexión

- [x] 3.1 En `RaidRealtimeService`, añadir la señal privada `hasConnected` (se marca en el primer `onopen` exitoso) y exponer `readonly isOffline = computed(() => this.hasConnected() && !this.isConnected())` (design D2). Verificación: tests del servicio — `isOffline` es `false` antes del primer intento, `true` tras una caída y `false` al restablecerse.
- [x] 3.2 En `frontend/src/app/component/header/header.component.ts`, mostrar el indicador con `@if` sobre `isOffline` (inyectando `RaidRealtimeService`): `mat-icon` con `matTooltip` y `aria-label` que informen de que las actualizaciones en tiempo real están interrumpidas y se está reintentando; la iconografía y la redacción del tooltip se deciden en implementación (Open Question del design). Verificación: tests del header — sin indicador antes del primer `onopen`, visible tras una caída, oculto al restablecerse.

## 4. Verificación general

- [x] 4.1 Ejecutar la suite completa del frontend (`pnpm test`) y `pnpm lint` + `pnpm format:check` (regla de AGENTS.md antes de commitear cambios del frontend). Verificación: todo en verde.

## Workflow follow-up

- Actualizar el punto 14 de `revisiones/2026-12-16-informe-revision-consolidado.md` marcándolo como atendido (parte principal por `fix-auth-interceptor-401-and-sse-reconnect`; residuos por este change) y anotar el punto 15 como wont-fix/downgraded con la razón (heartbeat SSE cubre la frescura; el polling actúa de red de seguridad de sesión).
- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
