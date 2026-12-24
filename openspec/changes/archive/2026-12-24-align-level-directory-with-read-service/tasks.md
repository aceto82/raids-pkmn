# Tasks

## 1. Persistencia activa en `level`

- [x] 1.1 Añadir a `LevelJpaRepository` las consultas derivadas por estado (`existsByIdAndStatus`, `findByIdAndStatus`, `findByIdInAndStatus`) y verificar que la aplicación arranca sin errores de resolución de queries derivadas
- [x] 1.2 Añadir a `LevelRepository` los métodos `exists`, `findById` y `findAllByIds` acotados a activos y verificar que compila sin implementaciones rotas
- [x] 1.3 Implementar los métodos en `LevelRepositoryAdapter` reutilizando la constante `ACTIVE_STATUS` y verificar con `LevelRepositoryAdapterTest` que cada método delega con el estado `"A"` y que los ids inexistentes/inactivos no aparecen en `findAllByIds`

## 2. Fachada de directorio en `LevelReadService`

- [x] 2.1 Exponer `exists`, `findById` y `findAllByIds` en `LevelReadService` devolviendo `LevelView` solo de niveles activos y verificar con `LevelReadServiceTest` el mapeo campo a campo y que un nivel inactivo (ausente del puerto) no se resuelve
- [x] 2.2 Verificar que `getLevels()` no cambia: `LevelReadServiceTest` y `LevelControllerTest` siguen en verde

## 3. Re-cablear `LevelDirectoryAdapter`

- [x] 3.1 Reescribir `LevelDirectoryAdapter` para inyectar `LevelReadService`, delegar los tres métodos y mapear `level.LevelView` → `raid.LevelView` (sin importar `LevelJpaRepository` ni la entidad `Level`), y verificar que `grep` no encuentra esas dependencias en el archivo
- [x] 3.2 Actualizar el Javadoc del puerto `LevelDirectory` para describir la delegación en `LevelReadService` y verificar que `RaidWriteService`/`RaidReadService` no requieren cambios
- [x] 3.3 Reorientar `LevelDirectoryAdapterTest` a mock de `LevelReadService` y verificar delegación y mapeo campo a campo, incluido que `findAllByIds` omite ids ausentes/inactivos

## 4. Verificación de integración

- [x] 4.1 Ejecutar `./mvnw test` en `backend/` y verificar que toda la suite pasa, incluidos los tests de `raid` que consumen `LevelDirectory`
- [x] 4.2 Verificar el comportamiento observable: crear una raid con el nivel inactivo del seed (Nivel 2) devuelve HTTP 400 y no persiste, y crearla con un nivel activo devuelve HTTP 201
