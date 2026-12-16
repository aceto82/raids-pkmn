# Tasks

## 1. Backend: modelo de datos

- [x] 1.1 Crear migración Flyway `V3__create_raid_tables.sql` con tablas `raid` y `raid_confirmation` (PK compuesta, FK a `gym`/`nivel`, `ON DELETE CASCADE`, índice `idx_raid_time`) y verificar que la aplicación arranca con `ddl-auto=validate` sin errores de validación.
- [x] 1.2 Crear entidad JPA `Raid` y `RaidConfirmation` con sus repositorios, y verificar con un test de integración (`@DataJpaTest` o equivalente) que persisten y consultan correctamente.

## 2. Backend: servicio de raids y API REST

- [x] 2.1 Implementar `RaidService` con creación validada (hora en `[now, now+3h]` contra el reloj del servidor) y listado de raids activas (`raid_time + 20min > now`) con datos de gym, nivel y conteo de confirmados (`initial_confirmed + confirmaciones`), incluyendo `confirmedByMe`; verificar con tests unitarios de servicio (horario válido, hora pasada, hora > 3h, exclusión de inactivas).
- [x] 2.2 Exponer `RaidController`: `GET /api/v1/raids`, `POST /api/v1/raids` (201/400/401), con DTOs de response; verificar con `@WebMvcTest` que los endpoints responden según spec y requieren sesión.
- [x] 2.3 Implementar confirmación y quitación de asistencia (`POST/DELETE /api/v1/raids/{id}/confirm`) con upsert idempotente por usuario y 404 si la raid no está activa; verificar con tests que no hay doble conteo y que quitar decrementa.
- [x] 2.4 Implementar `DELETE /api/v1/raids/{id}` restringido a `created_by` (204/403/401) con borrado en cascada de confirmaciones; verificar con tests de controlador y de servicio.
- [x] 2.5 Implementar limpieza programada `@Scheduled` horaria que elimina raids con `raid_time < now - 24h`; verificar con test que solo elimina las expiradas y conserva las activas.

## 3. Backend: stream SSE

- [x] 3.1 Implementar `RaidEventStreamRegistry` (registro de `SseEmitter` por usuario autenticado, con limpieza al desconectar) y el endpoint `GET /api/v1/raids/stream` (401 sin sesión); verificar con test que un cliente autenticado recibe el stream y uno no autenticado es rechazado.
- [x] 3.2 Publicar eventos `raid_created`, `raid_attendance_changed` y `raid_deleted` desde el servicio al crear, confirmar/quitar y eliminar; verificar con test de integración que los clientes conectados reciben el evento correspondiente con el payload correcto.

## 4. Frontend: servicio de raids y tiempo real

- [x] 4.1 Crear `Raid` model, `RaidsService` (listar, crear, confirmar, quitar, eliminar) siguiendo el patrón de los servicios existentes; verificar con tests del servicio (mock HTTP) las llamadas y el mapeo.
- [x] 4.2 Crear `RaidRealtimeService` singleton con `EventSource` al stream SSE, reconexión y refetch de lista al reconectar; verificar con tests que maneja los tres tipos de evento y agrupa notificaciones de raids nuevas en ventana ~3 s ("N raids nuevas").

## 5. Frontend: pantalla /raids

- [x] 5.1 Crear ruta `/raids` y `RaidsComponent` con listado de raids activas en tarjetas (combinación del diseño de tarjetas de Pokémon y gimnasios: sprite del jefe, tipos, nivel, gym, hora, confirmados, badges shiny/oscuro/clima) y estado vacío; verificar con tests del componente (lista renderizada, estado vacío).
- [x] 5.2 Agregar botón de confirmar/quitar asistencia por tarjeta con actualización optimista y reflejo del evento `raid_attendance_changed` en las demás tarjetas; verificar con tests del componente (toggle, conteo en tiempo real).
- [x] 5.3 Agregar modal de mapa (`MatDialog` con iframe OSM `export/embed.html` centrado en el gym) al hacer clic en la tarjeta, excluyendo el clic en el botón de confirmar; verificar con tests que el modal abre y se cierra correctamente.
- [x] 5.4 Agregar enlace de navegación a `/raids` en el header; verificar manualmente la navegación desde todas las pantallas.

## 6. Frontend: publicación desde el formulario y notificaciones

- [x] 6.1 Agregar botón "Publicar raid" en `/formato` con el mismo gating de validez que "Generar formato"; al publicar, llamar al backend y navegar a `/raids`; si el backend rechaza (400), mostrar el error con `MatSnackBar` y permanecer en el formulario; verificar con tests del componente (deshabilitado si inválido, navegación al publicar, error mostrado).
- [x] 6.2 Integrar `RaidRealtimeService` con la navegación: si hay raid nueva y la ruta actual no es `/raids`, mostrar la notificación agrupada; verificar con tests que la notificación aparece solo fuera de `/raids` y que dentro la lista se actualiza.

## 7. Verificación integral

- [x] 7.1 Prueba E2E manual con dos usuarios de Keycloak (credenciales las proporciona el usuario; no registrarlas en el repositorio): usuario A crea una raid, usuario B la ve aparecer en `/raids` (o recibe notificación si está en otra pantalla), B confirma asistencia y A ve incrementado el contador en tiempo real, B quita la confirmación, A elimina su raid y desaparece de la lista de B; verificar también que una hora inválida (> 3h o pasada) es rechazada y que el modal de mapa abre con las coordenadas correctas.

## 8. Ajustes de feedback de UI

- [x] 8.1 Agregar en el header una opción para navegar al home: botón "Inicio" y logo de la marca clicable
- [x] 8.2 Quitar el color de fondo propio del badge shiny para que se aprecie sobre la tarjeta de raid
- [x] 8.3 Cambiar el badge de clima: texto "Potenciado por el clima" con su icono de clima
- [x] 8.4 Agregar botón de eliminar en la tarjeta solo para el creador: el backend expone `canDelete` en la respuesta; el frontend elimina con actualización optimista y revierte ante error; verificar con tests de backend y frontend
- [x] 8.5 Verificar: suites de test de backend y frontend en verde y build de producción OK

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.