# Proposal

## Why

Hoy la aplicación solo genera un texto formateado para compartir: la información de la raid no se persiste en ningún lugar, por lo que no existe forma de saber qué raids están convocadas en un momento dado ni de coordinar asistencia entre jugadores. Almacenar las raids y exponerlas en una lista compartida en tiempo real convierte la app de un generador de texto en una herramienta real de coordinación.

## What Changes

- Nueva tabla `raid` y tabla `raid_confirmation` (migración Flyway V3) para persistir las raids convocadas y las confirmaciones de asistencia por usuario.
- Ciclo de vida de la raid: una raid está activa hasta 20 minutos después de su hora establecida; pasa a inactiva y desaparece de la lista; se elimina de la base de datos 24 horas después de su hora (limpieza programada).
- Nueva API REST protegida por Keycloak:
  - Listar raids activas.
  - Crear raid, validando que la hora establecida no sea anterior a la del servidor ni supere las 3 horas respecto a ella.
  - Confirmar y quitar confirmación de asistencia (por usuario, sin doble conteo).
  - Eliminar la raid, restringido a su creador.
- Stream de eventos Server-Sent Events (SSE) que notifica en tiempo real la creación de raids y los cambios de asistencia a todos los usuarios conectados.
- Nueva pantalla `/raids` en el frontend: lista de raids convocadas con tarjetas (combinación del diseño de tarjetas de Pokémon y de gimnasios), botón para confirmar/quitar asistencia y modal de mapa al hacer clic en la tarjeta.
- Notificación global en el frontend: si llega una raid nueva mientras el usuario está en otra pantalla, se muestra una notificación; si llegan varias, se notifica una sola vez indicando la cantidad.
- Nuevo botón "Publicar raid" en el formulario `/formato` que guarda la raid y navega a `/raids`. El flujo actual de generar texto y copiar se mantiene intacto.

## Capabilities

### New Capabilities

- `raid-service`: persistencia del ciclo de vida de las raids (creación validada, activas/inactivas/eliminadas), confirmación de asistencia por usuario, borrado por el creador y stream de eventos SSE en tiempo real.

### Modified Capabilities

- `frontend`: se agregan requisitos nuevos (pantalla de listado de raids, confirmación de asistencia, modal de mapa, notificaciones en tiempo real y publicación desde el formulario). Los requisitos existentes no cambian; el flujo de generación y copia de texto permanece igual.

## Impact

- **Backend**: nuevo módulo `raid` (entidad, repositorio, servicio, controladores, SSE), migración Flyway V3, tarea `@Scheduled` de limpieza, endpoints protegidos con la sesión de Keycloak existente (sin cambios en `backend-api-security`).
- **Frontend**: nueva ruta `/raids` con su componente y servicio, servicio global de notificaciones basado en `EventSource` (nativo del navegador, sin dependencias nuevas), enlace de navegación en el header, cambios en el formulario `/formato` para publicar.
- **Base de datos**: tablas nuevas `raid` y `raid_confirmation`; ninguna tabla existente se modifica.
- **Despliegue**: sin cambios en docker-compose; el SSE atraviesa el mismo proxy/origen que el resto de la API.