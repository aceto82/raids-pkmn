# Design

## Context

El stream SSE de raids se sirve desde `RaidEventStreamRegistry` (backend, módulo `raid`), que mantiene un registro en memoria de `SseEmitter` (uno por conexión) y difunde eventos a todos. Los emitters se crean con `new SseEmitter(0L)` (sin timeout), por lo que la petición async de Tomcat nunca expira y el callback `onTimeout` registrado es código muerto. La única detección actual de conexiones muertas es que un `broadcast` falle al enviar; como los eventos de dominio son esporádicos, un cliente que muere en silencio (cambio de red en móvil, NAT que descarta el estado TCP sin FIN/RST) queda acumulado indefinidamente reteniendo un socket y un contexto async. La aplicación ya tiene `@EnableScheduling` en `RaidsPkmnApplication` (lo usa `RaidCleanupJob`), de modo que la infraestructura de tareas programadas existe. Ver proposal.md para la motivación completa.

## Goals / Non-Goals

**Goals:**

- Detectar y retirar del registro los emitters de conexiones muertas en un plazo acotado, sin depender de que ocurra un evento de dominio.
- Mantener vivas las conexiones a través de proxies intermedios (evita cortes por idle timeout).
- Cero cambios en el frontend y en el contrato de la API.
- Dejar el código coherente con el comportamiento real (eliminar el `onTimeout` muerto ojustificar su presencia).

**Non-Goals:**

- No se toca la lógica de reconexión/backoff del frontend (`RaidRealtimeService`), ni el manejo de expiración de sesión en el stream (hallazgo frontend 14 del informe consolidado, cambio aparte).
- No se introduce `Last-Event-ID` ni reanudación de eventos perdidos: la resync tras reconexión ya existente cubre ese caso.
- No se añade autenticación/autorización nueva al stream.
- No se cambia el modelo de datos ni la configuración.

## Decisions

### D1. Heartbeat como comentario SSE, no como evento nombrado

El heartbeat se envía con `SseEmitter.event().comment("hb")`, que produce una línea `:hb` en el stream. La especificación SSE indica que las líneas que empiezan por `:` son comentarios ignorados por `EventSource`, por lo que **no hace falta ningún cambio en el frontend** y no hay riesgo de que un cliente los procese como evento de dominio. Alternativa descartada: evento nombrado (`event: heartbeat`) — obliga a tocar el frontend y contamina el canal de eventos de dominio.

### D2. Mantener `SseEmitter(0L)` + heartbeat como detector, en lugar de timeout moderado

Alternativa considerada: dar a los emitters un timeout moderado (p. ej. 5-30 min) y dejar que el `EventSource` reconecte solo. Se descarta porque cada expiración dispara `onopen` en el frontend → `resync` → recarga completa de la lista: churn periódico de reconexiones y carga innecesaria. Con `0L` + heartbeat se obtiene detección de conexiones muertas sin reconexiones forosas. El heartbeat además mantiene la conexión "caliente" ante proxies con idle timeout (típicamente 60 s), cosa que el timeout moderado empeora.

### D3. Tarea programada con `@Scheduled(fixedDelay = 30_000)` en el propio registry

Se añade al registry un método `@Scheduled(fixedDelay = 30_000)` que recorre los emitters y envía el comentario; los que fallen al enviar se retiran (misma política que `broadcast`). `fixedDelay` (no `fixedRate`) evita solapamientos si un envío se retrasa. El intervalo de 30 s es conservador: por debajo de los idle timeouts habituales de proxies y suficiente para que un socket muerto derive en `IOException` en pocos ciclos (la detección última depende del retransmisión TCP del cliente, ~15-30 min con `tcp_retries2` por defecto en Linux, pero mucho antes si llega un FIN/RST). Alternativa descartada: `SimpleAsyncTaskExecutor` con threads virtuales para los envíos — innecesario al volumen esperado (app de comunidad, instancia única); se valorará si el registro de suscriptores crece (ver Risks).

### D4. Eliminar el callback `onTimeout` muerto y actualizar el javadoc

Con timeout 0 la lambda `onTimeout` nunca se ejecuta; se elimina para que el código no sugiera una limpieza que no existe, y el javadoc de `subscribe()` se actualiza para reflejar que la limpieza de conexiones muertas la hace el heartbeat y los fallos de envío. Alternativa: mantenerlo como red de seguridad — descartada porque con `0L` es inalcanzable y confunde.

### D5. Reutilizar el patrón de testabilidad existente

El registry ya expone `createEmitter()` como fábrica sobreescrible para tests (spy). El heartbeat se prueba con el mismo mecanismo: espía que lanza excepción en `send` para simular conexión muerta y verificar que se retira del registro. El método de heartbeat será público (o package-private con test en el mismo paquete) para poder invocarlo de forma determinista en tests, sin esperar al scheduler.

## Risks / Trade-offs

- [Envío bloqueante en el thread del scheduler] → Con `fixedDelay` no hay solapamiento; los envíos son de bytes mínimos y el volumen de suscriptores es bajo (app de comunidad). Si en el futuro el registro crece mucho, mover los envíos a un executor dedicado (posible candidato a threads virtuales, ver hallazgo backend 6 del informe consolidado).
- [Detección de muerte silenciosa no es inmediata] → Un socket muerto sin FIN/RST solo falla al enviar cuando la pila TCP lo detecta (~15-30 min con configuración por defecto). Aun así es una mejora sustancial respecto a "nunca", y los cierres limpios (FIN/RST, lo más común) se detectan en el primer heartbeat siguiente.
- [Heartbeat cada 30 s = tráfico constante] → Despreciable: una línea `:hb` por conexión y 30 s. Mantiene las conexiones vivas ante proxies, que es un beneficio, no un coste.
- [Conflicto con el hallazgo B3 (eventos dentro de la transacción)] → Ninguno: el heartbeat no publica eventos de dominio ni toca transacciones; ambos cambios son independientes y pueden implementarse en cualquier orden.

## Migration Plan

No hay migración de datos ni cambios de contrato: despliegue normal del backend. Rollback: revert del commit (el heartbeat es aditivo; sin él, el sistema se comporta como hoy).

## Open Questions

(ninguna)
