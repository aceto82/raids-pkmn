# Design

## Context

Ver proposal.md (Why). El backend es un monolito Spring Boot 4.1 con PostgreSQL + Flyway, sesiones de Keycloak (OAuth2 authorization code) y endpoints bajo `/api/v1/...` protegidos por sesión. Hoy la base de datos es de solo lectura (`gym`, `nivel`). El frontend Angular 22 usa Material (M3), signals, standalone components y ya tiene un patrón de mapa embebido de OpenStreetMap (`export/embed.html`) en el formulario `/formato`, que contiene todos los datos de una raid (`RaidFormData`) pero no persiste nada. Despliegue: docker-compose con una instancia del backend.

## Goals / Non-Goals

**Goals:**
- Persistir raids y confirmaciones con ciclo de vida acotado (20 min activa, borrado a las 24 h de la hora de la raid).
- Sincronización en tiempo real de listas y contadores entre usuarios conectados con una única instancia de backend.
- Reutilizar al máximo los patrones existentes (mapa OSM embed, tarjetas Material, sesión Keycloak).

**Non-Goals:**
- No se modifica el flujo de generación/copiado de texto.
- No hay edición de raids una vez publicadas (solo eliminar y volver a crear).
- No se agrega buscador/filtros de raids ni mapa de ciudad; la lista es global.
- No se persiste información personal más allá del `preferred_username` de Keycloak como autor/confirmante.

## Decisions

### D1. Tiempo real: SSE con `SseEmitter` (descartado: WebSocket/STOMP, polling)
- Un único endpoint `GET /api/v1/raids/stream` por backend que mantiene `SseEmitter` por cliente autenticado, gestionados en un registro en memoria (`RaidEventStreamRegistry`).
- Eventos: `raid_created`, `raid_attendance_changed`, `raid_deleted`. Payload mínimo (id + campos a actualizar) para que el cliente parchee su lista.
- Por qué: los flujos son solo server→cliente; una instancia; `SseEmitter` no requiere dependencias nuevas ni STOMP. WebSocket agregaría infraestructura injustificada; polling perdería la sensación de "inmediato" y castigaría el servidor.
- Fiabilidad: el cliente Angular (`RaidRealtimeService`, singleton de root injector) reconecta con `EventSource` (reconexión nativa) y, en cada `onopen` tras una desconexión, fuerza un refetch de la lista para cubrir eventos perdidos.

### D2. Modelo de datos (Flyway V3)
```sql
CREATE TABLE raid (
    id                UUID PRIMARY KEY,
    gym_id            UUID NOT NULL REFERENCES gym(id),
    created_by        VARCHAR(255) NOT NULL,          -- preferred_username
    boss_id           INT NOT NULL,
    boss_name         VARCHAR(255) NOT NULL,
    boss_types        VARCHAR(100) NOT NULL,         -- CSV: "fire,flying"
    boss_shiny        BOOLEAN NOT NULL DEFAULT FALSE,
    boss_dark         BOOLEAN NOT NULL DEFAULT FALSE,
    nivel_id          UUID NOT NULL REFERENCES nivel(id),
    gym_color         VARCHAR(10) NOT NULL,
    weather_boosted   BOOLEAN NOT NULL DEFAULT FALSE,
    round             INT NOT NULL,
    initial_confirmed INT NOT NULL,
    raid_time         TIMESTAMPTZ NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE raid_confirmation (
    raid_id UUID NOT NULL REFERENCES raid(id) ON DELETE CASCADE,
    username VARCHAR(255) NOT NULL,
    confirmed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (raid_id, username)
);
CREATE INDEX idx_raid_time ON raid (raid_time);
```
- `boss_types` como CSV simple: la lista tiene ≤2 elementos y solo se lee completa; evita una tabla extra.
- Cantidad de confirmados = `initial_confirmed + COUNT(raid_confirmation)`, calculada en la consulta (JOIN + agregación) o con columna derivada; se elige cálculo en query para mantener una sola fuente de verdad.
- `raid_time` en `TIMESTAMPTZ`: el frontend envía ISO-8601 con offset; la validación y el ciclo de vida se hacen contra `now()` del servidor.

### D3. Ciclo de vida: filtro en lectura + limpieza programada
- "Activa" = `raid_time + interval '20 minutes' > now()`. La lista solo consulta raids activas; no se guarda estado.
- Limpieza: `@Scheduled(fixedRate = 1h)` elimina raids con `raid_time < now() - 24h` (las confirmaciones caen por `ON DELETE CASCADE`). Alternativa descartada: limpieza perezosa en cada lectura — acoplar escritura a lectura complica y no aporta con una instancia.
- Inactivación a los 20 min no necesita job: el filtro de lectura la excluye sola. El evento SSE `raid_deleted` solo se emite por borrado del creador; la expiración por tiempo se refleja en el frontend por el refetch periódico/reconexión (ver D5).

### D4. API y seguridad
- `GET /api/v1/raids` — lista activa (datos de gym por JOIN, sin N+1).
- `POST /api/v1/raids` — crea; valida `raid_time` en `[now, now+3h]` contra el reloj del servidor; 400 con mensaje si fuera de rango.
- `POST /api/v1/raids/{id}/confirm` / `DELETE /api/v1/raids/{id}/confirm` — upsert/borrado en `raid_confirmation` con el `preferred_username` de la sesión; 404 si la raid no está activa.
- `DELETE /api/v1/raids/{id}` — solo `created_by`; 403 para otros.
- `GET /api/v1/raids/stream` — SSE autenticado (usa la misma sesión cookie; `EventSource` las envía same-site/credentials include).
- El paquete `raid` sigue la estructura por módulo ya usada (`entity`, `repository`, `service`, `web`, `response`), sin frameworks nuevos.

### D5. Frontend
- **`/raids`** (nueva ruta + `RaidsComponent`): tarjetas que combinan el estilo de las tarjetas de Pokémon (sprite del jefe, tipos con iconos de `pokemon-type-colors`) y las de gimnasio (acento/color, nombre y dirección). Datos: jefe+sprite, nivel, gym, hora, confirmados, badge shiny/oscuro/clima.
- **Confirmación**: botón toggle por tarjeta; el estado "yo confirmé" viene del backend en el listado (`confirmedByMe`) y se actualiza optimista/confirmado con la respuesta.
- **Modal de mapa**: `MatDialog` con el mismo iframe de OSM `export/embed.html` centrado en las coordenadas del gym (patrón ya existente en `/formato`). Click en la tarjeta abre el modal; el botón de confirmación detiene la propagación.
- **`RaidRealtimeService`** (singleton): abre el `EventSource` al iniciar sesión; maneja `raid_created` (si la ruta actual es `/raids` → agregar/actualizar la lista; si no → notificación), `raid_attendance_changed` (parchar contador) y `raid_deleted` (quitar de la lista). Agrupación de notificaciones: ventana de ~3 s con contador ("3 raids nuevas") usando un `MatSnackBar` único.
- **Refetch ante eventos de tiempo**: la expiración de 20 min no genera evento SSE; el listado se refresca al reconectar el stream y con un intervalo ligero (p. ej. cada 60 s) mientras la pantalla `/raids` esté activa, para que las raids caduquen solas.
- **Formulario**: botón "Publicar raid" (mismo gating de validez que "Generar formato") → `POST` → navegar a `/raids`; error del backend se muestra con `MatSnackBar`.
- **Header**: enlace de navegación a `/raids`.

## Risks / Trade-offs

- [Eventos SSE perdidos si el servidor se reinicia o el cliente se desconecta] → refetch completo al reconectar + intervalo de refrescado en `/raids`; el servidor es la fuente de verdad.
- [Un `SseEmitter` por cliente consume un hilo/socket] → volumen esperado bajo (app de comunidad local); si crece, se puede migrar a WebSocket sin cambiar la API REST.
- [`raid_time` depende del offset del cliente] → se almacena en `TIMESTAMPTZ` (instante absoluto); la validación es contra el reloj del servidor, por lo que un cliente con reloj desfasado solo afecta su propia experiencia de envío.
- [Carreras al confirmar dos veces rápido] → la PK compuesta `(raid_id, username)` hace el upsert idempotente; el conteo se recalcula siempre desde la tabla.
- [Borrado a las 24 h con job horario] → una raid puede quedar visible como inactiva hasta 1 h después de las 24 h… no: la inactividad ocurre a los 20 min, el borrado solo libera espacio; el filtro de lectura ya la excluye.

## Migration Plan

1. Migración Flyway V3 aditiva (tablas nuevas e índices); no toca datos existentes. Rollback: `DROP TABLE raid_confirmation, raid;` (ningún flujo existente depende de ellas).
2. Desplegar backend; los nuevos endpoints quedan protegidos por la configuración de seguridad existente.
3. Desplegar frontend; la ruta `/raids` y el servicio SSE son aditivos.
4. Pruebas E2E con dos usuarios de Keycloak (las credenciales las proporciona el usuario, no se registran en el repositorio).

## Open Questions

- Ninguna bloqueante. Queda diferido (sin impacto en specs): si se quiere notificación también al quitar/confirmar asistencia estando fuera de `/raids`, y el tono/colores finos de las tarjetas (se resolviera con el diseño visual existente).