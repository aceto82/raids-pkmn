# Tasks

## 1. Reubicación de paquetes (sin cambiar código)

- [x] 1.1 Mover `entity` → `domain`, `port` → `application/port/out`, `service` → `application`, `repository` → `adapter/out/persistence`, `web`/`response` → `adapter/in/web` y la infraestructura de `service` (`RaidCleanupJob`, `RaidEventListener`, `RaidEventStreamRegistry`, `RaidEvent`) → `adapter/out/{scheduling,streaming}` con `git mv`, actualizando los `package` e imports; verificar que `./mvnw test` en `backend/` compila y la suite de raid pasa sin cambios de comportamiento.
- [x] 1.2 Reubicar los tests de `backend/src/test/java/com/raids/pkmn/raid/` para que sigan a los nuevos paquetes (`domain`, `application`, `adapter/...`) y verificar que `./mvnw test` en `backend/` pasa en verde.

## 2. Puertos de salida de persistencia y eventos

- [x] 2.1 Definir `application/port/out/RaidRepository` y `RaidConfirmationRepository` con las operaciones que usan los servicios y un `RaidPage<T>` propio de aplicación (sin tipos de Spring Data), e implementar ambos puertos en `adapter/out/persistence` sobre los repositorios JPA existentes; verificar con los tests de repositorio y de servicio adaptados que las consultas, el conteo por usuario y `insertIfAbsent` se comportan igual.
- [x] 2.2 Definir `application/port/out/RaidEventPublisher` y su implementación en `adapter/out/streaming` sobre `ApplicationEventPublisher`, conservando la difusión `AFTER_COMMIT` vía `RaidEventListener`; verificar con los tests de servicio que los eventos se publican solo cuando el conteo cambia (confirm/unconfirm) y en create/delete.
- [x] 2.3 Mover la factoría de `RaidCreateCommand` desde `raid.web` al `RaidController` (o a un método estático de `adapter/in/web`) y eliminar la importación de `raid.web` en `application/`; verificar con `RaidCreateRequestValidationTest` y `RaidControllerTest` que la validación en el borde se mantiene.

## 3. Servicios de aplicación y dominio con comportamiento

- [x] 3.1 Crear `domain/RaidSchedule` con las ventanas (20 min / 3 h / 24 h) y `validatePublication`, y `isActive(now)` / `canBeDeletedBy(username)` / `isExpired(now)` en `Raid`, moviendo `isActive` y `validateSchedule` desde el servicio; verificar con tests unitarios de dominio que las reglas de ventana (incluido el borde de 3 h y de 20 min) se comportan igual.
- [x] 3.2 Dividir el servicio en `RaidWriteService` (`create`, `confirm`, `unconfirm`, `delete`, `cleanupExpired`) y `RaidReadService` (`listActive`), inyectando solo puertos de `application/port/out`; verificar que `RaidCleanupJob` usa el servicio de escritura y que los tests de servicio divididos pasan.
- [x] 3.3 Dividir `RaidServiceTest` en tests de escritura y de lectura contra los puertos (fakes/mocks de `RaidRepository`, `RaidConfirmationRepository` y directorios, sin repositorios JPA concretos) y verificar que cubren: límite de 20 raids activas, idempotencia de confirmaciones, 404 de raid inactiva, 403 al eliminar ajena y resolución en lote del listado.

## 4. Vistas de aplicación y mapeo en el borde web

- [x] 4.1 Introducir `application/RaidDetailView` y hacer que ambos servicios la devuelvan (sin `RaidResponse` ni `GymResponse`/`LevelResponse` en `application/`); verificar con los tests de servicio que la vista lleva gimnasio, nivel y pokémon resueltos en lote.
- [x] 4.2 Crear `adapter/in/web/RaidResponseAssembler` que mapee `RaidDetailView` → `RaidResponse`/`RaidPageResponse` (incluidos `GymResponse`, `LevelResponse` y `RaidSprites`) y usarlo desde `RaidController`; verificar con `RaidControllerTest` que rutas, códigos de estado y payloads JSON son idénticos.
- [x] 4.3 Hacer que `RaidEvent.Created` transporte `RaidDetailView` y que el registry de streaming serialice el mismo JSON de cable que hoy; verificar con `RaidEventStreamRegistryTest` que `raid_created`, `raid_attendance_changed`, `raid_deleted` y el heartbeat se difunden igual.

## 5. Prescripción de AGENTS.md y verificación integral

- [x] 5.1 Reescribir la sección de estructura backend de `AGENTS.md` prescribiendo `domain`/`application`/`adapter` con las reglas de dependencia acordadas, declarando `gym`, `level` y `pokemon` como migración pendiente; verificar que el documento describe la estructura que el código de `raid` ya implementa.
- [x] 5.2 Ejecutar la suite completa de backend (`./mvnw test` en `backend/`) y verificar que no hay regresiones; verificar además que `grep` no encuentra en `application/` ni `domain/` imports de `org.springframework.data`, `jakarta.persistence` fuera de `domain/` ni de `raid.adapter`/`raid.web` en `domain/`.
- [x] 5.3 Confirmar que el frontend no requirió cambios y que los tests E2E existentes siguen verdes sin tocar `frontend/`; verificar que no se modificaron migraciones Flyway ni `application.yml`.
