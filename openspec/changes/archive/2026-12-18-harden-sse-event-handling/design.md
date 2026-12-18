# Design

## Context

Ver proposal.md — Why (residuos del punto 14 del informe 2026-12-16, verificados vigentes contra el código). Estado actual relevante:

- `RaidRealtimeService` (singleton de raíz) ya tiene reconexión con backoff acotado, `resync` tras reconexión y notificación agrupada de raids nuevas (change `fix-auth-interceptor-401-and-sse-reconnect`, archivado).
- `listen()` hace `JSON.parse((event as MessageEvent).data as string) as T` sin protección: un payload inválido lanza dentro del listener del `EventSource`.
- El snackbar de "raids nuevas" engancha `.onAction().subscribe(...)` sin limpieza explícita; el Subject `_onAction` de Material se completa al eliminarse el snackbar (no hay leak hoy, pero es comportamiento implícito no documentado en el código).
- `isConnected` es una `signal` que ningún consumidor lee (el design del change anterior lo dejó como follow-up).
- El backend manda heartbeat SSE cada 30 s y retira clientes muertos (change `add-sse-heartbeat`): las caídas se detectan en ≤30 s y el flujo reconectar → resync ya funciona.
- `header.component.ts` es standalone con `ChangeDetectionStrategy.OnPush`, ya importa `MatIconModule` y `MatTooltipModule`.

## Goals / Non-Goals

**Goals**

- Que un evento malformado del stream se omita con un aviso registrados, sin romper el stream ni los eventos posteriores.
- Limpieza explícita del ciclo de vida de la suscripción `onAction()`.
- Exponer el estado de conexión a la UI de forma que el header pueda mostrar un indicador sin parpadeo en la carga inicial.

**Non-Goals**

- Cambios de backend (heartbeat, timeout, endpoint SSE): no se tocan.
- Lógica de redirección a login por sesión caducada: ya la cubre el change anterior (reconexión + interceptor HTTP + polling de `/raids` como red de seguridad; ver discusión del informe sobre el punto 15).
- Indicador de "calidad" de conexión o de cantidad de eventos perdidos: solo conectado/caído.
- Rediseño del sistema de notificaciones/snackbar.

## Decisions

### D1. Parsing tolerante: `try/catch` + aviso + omitir

En `listen()`, envolver `JSON.parse` en `try/catch`; ante fallo, `console.warn` con el nombre del evento y el error, y retornar sin emitir (el stream sigue vivo: una excepción en un listener no rompe `EventSource`, pero queda un error no capturado y el evento perdido sin rastro).

Alternativas consideradas y descartadas:

- **Disparar `resync` cuando falla el parsing**: un payload malformado no implica divergencia de estado (los eventos son de primera parte y el backend los serializa); fuerzo una recarga por un mensaje inválido suelto. Si se llegara a sospechar divergencia, el heartbeat + reconexión ya cubren la caída real.
- **Validar la forma del payload (guards/typado en runtime)**: sobreingeniería para eventos de primera parte con contrato interno; el cast `as T` existente se mantiene. Reconsiderar solo si el stream se expone a terceros.

### D2. Indicador en el header, gateado por "ya conectó alguna vez"

- **Ubicación**: `header-actions` del header (siempre visible en todas las pantallas), con `@if` sobre una señal derivada. El servicio es global (las notificaciones de raids nuevas se muestran desde cualquier pantalla), así que el indicador tampoco debe estar atado a `/raids`.
- **Gate anti-parpadeo**: añadir al servicio una señal privada `hasConnected` (se marca en el primer `onopen`) y exponer `readonly isOffline = computed(() => this.hasConnected() && !this.isConnected())`. En la carga inicial `hasConnected=false` → no hay indicador hasta el primer fallo real (cubre el escenario "Sin parpadeo en la carga inicial" del spec).
- **Representación**: `mat-icon` con tooltip y `aria-label` explicando que las actualizaciones en tiempo real están interrumpidas y se está reintentando. La iconografía exacta (p. ej. `wifi_off`) y el texto del tooltip se afinan en implementación sin cambiar el spec.
- **OnPush**: el header lee la señal directamente en la template; no se necesita nada extra (las señales activan la CD del componente OnPush).

Alternativas consideradas y descartadas:

- **Banner en la pantalla `/raids`**: el stream es global; un usuario en `/gyms` con el stream caído tampoco recibiría raids nuevas y no vería nada.
- **Icono siempre visible (conectado/caído)**: ruido permanente para un estado que casi siempre es "conectado".
- **Mostrar el indicador también antes del primer `onopen`**: parpadeo en cada carga de página (el spec lo excluye explícitamente).

### D3. Limpieza de `onAction()` con `takeUntilDestroyed`

Inyectar `DestroyRef` en el servicio y aplicar `takeUntilDestroyed(this.destroyRef)` a la suscripción de `onAction()` (en contexto de callback de `setTimeout` no hay injection context, por eso la forma explícita con `DestroyRef`). El comportamiento observable no cambia (Material ya completaba el Subject al eliminarse el snackbar); se hace explícito y a prueba de cambios de comportamiento en Material.

Alternativas consideradas y descartadas:

- **No hacer nada**: es lo actual; el punto es que la dependencia del auto-complete de Material es implícita.
- **Referencia manual + `unsubscribe()` en `ngOnDestroy`**: funciona pero añade boilerplate; `takeUntilDestroyed` es el patrón idiomático en Angular moderno.

## Risks / Trade-offs

- [El indicador aparece en parpadeos de red transitorios (el `onerror` marca `isConnected=false` aunque `EventSource` esté reconectando solo)] → aceptable: el estado es veraz ("actualizaciones interrumpidas, reintentando") y la recuperación suele ser de segundos; el indicador desaparece en el `onopen`.
- [`console.warn` ruidoso si el backend enviara muchos eventos malformados] → los eventos son de primera parte; un evento malformado es un bug que conviene hacer visible, no enmascarar.
- [Señal `isOffline` mal gateada y parpadeo en carga] → cubierto por el escenario del spec + test en el spec del servicio/header.
- [Tests del indicador frágiles si mockean mal el servicio] → testear el header con un servicio fake de `RaidRealtimeService` (señales reales), no con spies de `EventSource`.

## Migration Plan

No aplica: cambio solo de frontend, sin datos ni contratos de API. Rollback = revert del commit.

## Open Questions

- Representación visual exacta del indicador (icono concreto vs. punto de color) y redacción final del tooltip: decisionable en implementación sin cambiar specs, approach ni tasks.
