# Tasks

## 1. Backend — renombrar la feature `niveles` a `level` (BD excluida)

- [x] 1.1 Renombrar el paquete `com.raids.pkmn.niveles` a `com.raids.pkmn.level` y las clases `Nivel`→`Level`, `NivelJpaRepository`→`LevelJpaRepository`, `NivelesService`→`LevelService`, `NivelesController`→`LevelController`, `NivelResponse`→`LevelResponse`; la entidad `Level` mantiene `@Table(name = "nivel")` y mapea sus campos inglés (`description`, `icon`, `status`, `order`) a las columnas físicas en español con `@Column(name = "...")`. Verificación: `mvn -q compile` en verde y `ddl-auto=validate` pasando en un test de arranque (sin migración Flyway nueva).
- [x] 1.2 Cambiar el endpoint a `GET /api/v1/levels` con `LevelResponse` en inglés (`id`, `description`, `icon`, `status`) y actualizar `RaidService`/`RaidResponse` a referenciar `Level`. Verificación: tests de controller/servicio de levels actualizados y en verde (`mvn -q test`).
- [x] 1.3 Actualizar los tests existentes de la feature (service, controller y los que siembren/consulten niveles) a los nuevos nombres. Verificación: suite completa en verde (`mvn -q test`).

## 2. Backend — paginar el listado de raids activas

- [x] 2.1 Añadir al repositorio `findByRaidTimeAfter(Pageable, OffsetDateTime)` ordenado por `raid_time` ascendente con desempate por `id`, y crear `RaidPageResponse` con el mismo shape plano que `GymPageResponse` (`content`, `totalPages`, `totalElements`, `pageNumber`, `pageSize`). Verificación: test de repositorio (slice) que cubra orden y paginación.
- [x] 2.2 Refactorizar `RaidService.listActive` para devolver `Page`/respuesta paginada conservando la resolución en lote de confirmados, gimnasio, nivel y sprites solo sobre el contenido de la página; `RaidController.listActive` acepta `page` (default 0) y `size` (default razonable, recortado a `Pagination.MAX_PAGE_SIZE`). Verificación: tests de `RaidServiceTest`/`RaidControllerTest` actualizados para paginación y tope de `size`.

## 3. Backend — límite de 20 raids activas por usuario

- [x] 3.1 Añadir `countByCreatedByAndRaidTimeAfter(String, OffsetDateTime)` al repositorio, la constante `MAX_ACTIVE_RAIDS_PER_USER = 20` y el chequeo en `RaidService.create` que lanza una nueva excepción de dominio `RaidLimitExceededException`. Verificación: tests de `RaidServiceTest` (crea la vigésima, rechaza la vigésima primera, libera plaza tras eliminar).
- [x] 3.2 Mapear `RaidLimitExceededException` a **409** en `GlobalExceptionHandler` con `ErrorResponse` descriptivo. Verificación: test de controller que ejecute el flujo 409 contra el endpoint de creación.

## 4. Frontend — nomenclatura en inglés (`Level`, `bossDark`)

- [x] 4.1 Renombrar `models/nivel.ts`→`models/level.ts` (`Level` con `id`, `description`, `icon`, `status`) y `service/niveles.service.ts`→`service/level.service.ts` apuntando a `/api/v1/levels`; actualizar todos los consumidores (store/selección de nivel en `GymComponent`, etc.). Verificación: `pnpm build` y specs actualizados en verde.
- [x] 4.2 Renombrar `bossOscuro`→`bossDark` en `RaidFormData`, `FormatService` y `GymComponent` (controles y mapeo), sin cambiar los labels visibles ni el texto generado. Verificación: `format.service.spec.ts` y specs de `GymComponent` actualizados y en verde; el texto formateado no cambia (casos borde cubiertos por los specs existentes).

## 5. Frontend — paginación en servidor de la pantalla de raids

- [x] 5.1 Actualizar `raids.service.ts` para consumir la respuesta paginada (`RaidPage` con `content` y metadatos) y adaptar `RaidsComponent` con paginador en servidor (tamaño de página por defecto 8, estilo del paginador de `GymsComponent`); los eventos SSE actualizan la página visible y `raid_created` recarga la página actual. Verificación: specs de `raids.service` y `RaidsComponent` actualizados (paginación, recarga por SSE, estado vacío) y en verde.

## 6. Verificación de integración

- [x] 6.1 Ejecutar la verificación completa: backend `mvn -q verify` y frontend `pnpm format:check`, `pnpm lint` y `pnpm test` en verde; revisar que no queden referencias a `niveles`/`bossOscuro`/`/api/v1/niveles` en código de producción (`rg`).
- [x] 6.2 Prueba manual E2E del flujo completo con autenticación real (pedir al usuario las credenciales de prueba): publicar raid, ver listado paginado, confirmar asistencia, y alcanzar el límite de 20 raids activas para verificar el 409 con mensaje.