# Design

## Context

Ver `proposal.md` — Why. Estado actual verificado en el código:

- La feature `niveles` (paquete `com.raids.pkmn.niveles`) usa español en entidad (`Nivel` con columnas `descripcion`, `icono`, `estado`), respuesta JSON (`NivelResponse`), servicio (`NivelesService`) y controller (`/api/v1/niveles`). El resto de features está en inglés.
- `RaidController.listActive` devuelve `List<RaidResponse>` sin paginar; `RaidService.listActive` resuelve en lote gimnasio, nivel, sprites y conteos de confirmación sobre la lista completa.
- Gimnasios y Pokémon ya paginan en servidor con `Pageable` y una respuesta plana (`GymPageResponse`: `content`, `totalPages`, `totalElements`, `pageNumber`, `pageSize`), con el tope compartido `shared/web/Pagination.MAX_PAGE_SIZE = 100`.
- `GlobalExceptionHandler` ya mapea excepciones de dominio (`UnknownNivelException`, `InvalidRaidScheduleException`, etc.) a 400 y `NotFoundException` a 404.
- `ddl-auto=validate`: el esquema lo gobierna Flyway; la tabla `nivel` y sus columnas en español son inmutables por decisión del change.
- Frontend: `RaidsComponent` consume `raids.service.listRaids()` (lista completa) + SSE para actualizaciones optimistas; `GymsComponent` ya tiene paginador en servidor reutilizable como referencia.

## Goals / Non-Goals

**Goals:**
- Unificación de nombres a inglés en la feature `niveles` (código y contrato JSON) sin tocar la base de datos.
- Alinear la capa de formulario del frontend con la API (`bossOscuro` → `bossDark`).
- Paginación en servidor del listado de raids activas reutilizando el patrón y el tope existentes.
- Límite de 20 raids activas por usuario con rechazo 409.

**Non-Goals:**
- No se crea ni modifica ninguna migración Flyway ni columna de la BD.
- No se introduce rate limiting por tiempo (solo el cap de raids activas).
- No se renombra la tabla `nivel` ni se toca el seed.
- No se cambia el flujo SSE ni los eventos de dominio.

## Decisions

### D1. Renombrar la feature a `level` mapeando la tabla `nivel` existente
La entidad pasa a `Level` (campos `description`, `icon`, `status`, `order`) con `@Table(name = "nivel")` y `@Column(name = "descripcion")` etc.; el repositorio, servicio, controller y response se renombran en consecuencia (`LevelService`, `LevelController`, `LevelResponse`, `LevelJpaRepository`). El paquete pasa de `niveles` a `level`.
- **Por qué:** un único vocabulario en código y JSON; `ddl-auto=validate` sigue pasando porque los nombres físicos no cambian.
- **Alternativa descartada:** dejar los campos Java en español y traducir solo en el DTO — mantiene dos vocabularios y la deuda vuelve.

### D2. Endpoint `/api/v1/levels` (BREAKING asumiendo consumidor único)
Se renombra la ruta junto con los campos. El frontend es el único consumidor (verificado: solo `niveles.service.ts` la usa) y se actualiza en el mismo change.
- **Alternativa descartada:** mantener `/api/v1/niveles` — dejaría una ruta en español que contradice el objetivo de unificación.

### D3. Paginación de raids con el patrón de gimnasios
`GET /api/v1/raids` acepta `page` (default 0) y `size` (default razonable, recortado a `Pagination.MAX_PAGE_SIZE`). El servicio usa un método de repositorio paginado (`Page<Raid> findByRaidTimeAfter(Pageable pageable, OffsetDateTime cutoff)`) y una nueva `RaidPageResponse` con el mismo shape plano que `GymPageResponse`. La resolución en lote de confirmados/gimnasio/nivel/sprites se conserva, aplicándola solo al contenido de la página.
- **Orden:** `raid_time` ascendente (desempate por `id`) para que la paginación sea determinista; las raids más próximas primero es lo útil para el usuario.
- **Alternativa descartada:** paginar en memoria sobre la lista activa — invierte el objetivo (seguiría cargando todo) y no escala.

### D4. Límite de 20 como conteo al crear, con excepción de dominio propia
En `RaidService.create`, antes de persistir: `countByCreatedByAndRaidTimeAfter(username, now - ACTIVE_WINDOW) >= 20` lanza `RaidLimitExceededException`, mapeada a **409** en `GlobalExceptionHandler` (el límite es un conflicto de estado, no un error de petición ni de negocio de validación de campos). Constante `MAX_ACTIVE_RAIDS_PER_USER = 20` junto a las otras constantes de ciclo de vida.
- **Por qué 409 y no 400:** el cuerpo de la petición es válido; el conflicto es que el usuario ya está al máximo.
- **Race condition aceptada:** dos creaciones concurrentes podrían superar el cap en 1. Se asume riesgo bajo (el cap frena spam, no es una garantía transaccional); mitigación futura posible con índice único parcial si hiciera falta.

### D5. Frontend: nomenclatura y paginador
- `models/nivel.ts` → `models/level.ts` (`Level` con `id`, `description`, `icon`, `status`); `niveles.service.ts` → `level.service.ts` apuntando a `/api/v1/levels`.
- `RaidFormData.bossOscuro` → `bossDark`, igual en `FormatService` y controles de `GymComponent`. Los labels visibles en la UI ("Oscuro") no cambian: son texto para usuarios en español.
- `RaidsComponent`: paginación en servidor con paginador del estilo ya usado en `GymsComponent` (tamaño de página por defecto 8, consistente con gimnasios). Los eventos SSE actualizan la página actual; `raid_created` provoca recarga de la página visible (simple y coherente con el resync ya existente al reconectar).
- **Alternativa descartada:** mantener la lista completa en el cliente — contradice el requisito de paginación y el crecimiento de raids activas.

## Risks / Trade-offs

- [Breaking change de API (`/api/v1/raids` y `/api/v1/levels`)] → Desplegar backend y frontend juntos; no hay consumidores externos conocidos. Rollback: redeploy de ambas versiones anteriores (no hay estado que migrar).
- [Cap de 20 con race condition] → Riesgo aceptado y documentado en D4; el cap es anti-spam, no una garantía estricta.
- [Paginación + SSE: raids nuevas pueden aparecer en otras páginas] → Ya existe resync al reconectar; se acepta consistencia eventual por página. El evento `raid_created` recarga la página visible.
- [`ddl-auto=validate` con entidad renombrada] → Verificar en test de integración que la validación de esquema pasa con los `@Column`/`@Table` mapeando los nombres físicos en español.
- [Renombrar `bossOscuro` toca `FormatService` y sus specs] → El texto generado no cambia (solo el nombre del campo); los specs de `format.service` se actualizan de forma mecánica.

## Migration Plan

1. Implementar backend (rename `level`, paginación, cap) y frontend (modelos, servicios, paginador) en el mismo release.
2. Sin migración de BD: no hay pasos de datos.
3. Verificación manual del flujo completo (publicar raid, listar paginado, confirmar, límite 409) con autenticación real.
4. Rollback: redeploy de la versión anterior de backend+frontend a la vez.

## Open Questions

- (ninguna bloqueante) El tamaño de página por defecto en el frontend (propuesto 8, igual que gimnasios) puede ajustarse después sin cambiar specs ni tareas.