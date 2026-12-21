# Tasks

## 1. Dominio y puertos de salida

- [x] 1.1 Mover `Level` a `level/domain/` sin cambiar el mapeo JPA; verificar que no quedan referencias a `level.entity` en `src/main`
- [x] 1.2 Crear `LevelView` (record: `id`, `description`, `icon`, `status`) en `level/application/`; verificar que no importa Spring Data, JPA ni tipos web
- [x] 1.3 Crear el puerto `LevelRepository` en `level/application/port/out/` con `findActiveLevels()` devolviendo `List<Level>`; verificar que `application/` no importa `org.springframework.data`, `jakarta.persistence` ni `org.springframework.web`

## 2. Persistencia y servicio de lectura

- [x] 2.1 Mover `LevelJpaRepository` a `level/adapter/out/persistence/` y crear `LevelRepositoryAdapter` que delegue en `findByStatusOrderByOrderAsc("A")` (literal encapsulado en el adapter); verificar con `LevelRepositoryAdapterTest` (mock de `LevelJpaRepository`) que se invoca con `"A"` y que la clase implementa `LevelRepository`
- [x] 2.2 Crear `LevelReadService` en `level/application/` que delega en `LevelRepository` y mapea a `LevelView` preservando el orden del catálogo; verificar con `LevelReadServiceTest` (mock de `LevelRepository`) y eliminar `LevelService`
- [x] 2.3 Verificar que `LevelReadService` no importa `LevelJpaRepository` ni tipos de Spring Data/JPA/web (grep sobre `level/application`)

## 3. Adapter web

- [x] 3.1 Mover `LevelController` y `LevelResponse` a `level/adapter/in/web/` conservando el endpoint `GET /api/v1/levels`; verificar que `LevelControllerTest` (movido a la misma ruta) sigue en verde con Testcontainers
- [x] 3.2 Crear `LevelResponseAssembler` que mapee `LevelView` → `LevelResponse`, eliminando `LevelResponse.from(Level)`; verificar que el controller no importa `level.domain.Level` ni `level.repository`

## 4. Consumidor cruzado `raid`

- [x] 4.1 Actualizar el import de `LevelJpaRepository` en `raid/adapter/out/directory/LevelDirectoryAdapter` a `level/adapter/out/persistence/` sin cambiar su comportamiento; verificar con `LevelDirectoryAdapterTest` que `exists`/`findById`/`findAllByIds` siguen en verde

## 5. Verificación integral

- [x] 5.1 Ejecutar `./mvnw test` completo en `backend/` y verificar que la suite queda en verde sin cambios en migraciones Flyway ni en el frontend
- [x] 5.2 Verificar con grep que ningún paquete de `level/application` ni de `level/domain` importa infraestructura web/Spring Data y que `LevelJpaRepository` solo se referencia desde `level/adapter/out/persistence`, `raid/adapter/out/directory` y tests

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
