# Tasks

## 1. Dominio y puertos de salida

- [x] 1.1 Mover `Gym` a `gym/domain/`, `GymNotFoundException` a `gym/domain/exception/` y `GpsCoordinates` a `gym/domain/` sin cambiar el mapeo JPA; verificar que no quedan referencias a `gym.entity`, `gym.exception` ni `gym.model` en `src/main`
- [x] 1.2 Crear `GymView` (con `GpsCoordinates` anidado) y `GymPage` en `gym/application/`; verificar que ninguno importa Spring Data, JPA ni tipos web
- [x] 1.3 Crear el puerto `GymRepository` en `gym/application/port/out/` con `search`, `findById`, `findAllByIds` y `exists` devolviendo `Gym`/`GymPage<Gym>`; verificar que `application/` no importa `org.springframework.data`, `jakarta.persistence` ni `org.springframework.web`

## 2. Persistencia y servicio de lectura

- [x] 2.1 Mover `GymJpaRepository` a `gym/adapter/out/persistence/` y crear `GymRepositoryAdapter` trasladando literalmente el dispatch de filtros y el `Specification` desde `GymService`, con traducción `Page<Gym>` → `GymPage<Gym>`; verificar con `GymRepositoryAdapterTest` (mock de `GymJpaRepository`) que el dispatch y la traducción son correctos y que la clase implementa `GymRepository`
- [x] 2.2 Crear `GymReadService` en `gym/application/` que delega en `GymRepository` y mapea a `GymView`/`GymPage<GymView>` (incluyendo `getGym` con `GymNotFoundException`, `findById`, `findAllByIds` y `exists`); verificar con `GymReadServiceTest` (mock de `GymRepository`) y eliminar `GymService`
- [x] 2.3 Verificar que `GymReadService` no importa `GymJpaRepository` ni tipos de Spring Data/JPA/web (grep sobre `gym/application`)

## 3. Adapter web

- [x] 3.1 Mover `GymController`, `GymResponse` y `GymPageResponse` a `gym/adapter/in/web/` conservando endpoints, validación `@Min(0)` y clamp de `size`; verificar que `GymControllerTest` (movido a la misma ruta) sigue en verde con Testcontainers
- [x] 3.2 Crear `GymResponseAssembler` que mapee `GymView` → `GymResponse` y `GymPage<GymView>` → `GymPageResponse`, eliminando `GymResponse.from(Gym)` y `GymPageResponse.from(Page<Gym>)`; verificar que el controller no importa `gym.domain.Gym` ni `Page`
- [x] 3.3 Actualizar el import de `GymNotFoundException` en `GlobalExceptionHandler`; verificar que `GlobalExceptionHandlerTest` pasa

## 4. Desacoplar `raid` de la persistencia de `gym`

- [x] 4.1 Cambiar `GymDirectoryAdapter` para delegar `exists`/`findById`/`findAllByIds` en `GymReadService` y traducir la `GymView` de `gym` a la `GymView` de `raid`; verificar con `GymDirectoryAdapterTest` reescrito mockeando `GymReadService` y que `raid` ya no importa `gym.entity.Gym` ni `gym.repository.GymJpaRepository`
- [x] 4.2 Actualizar imports de `gym.entity`/`gym.repository` en tests de `raid` (p. ej. `RaidRepositoryTest`); verificar que `./mvnw test` en `backend/` pasa para esos tests

## 5. Verificación integral

- [x] 5.1 Ejecutar `./mvnw test` completo en `backend/` y verificar que la suite queda en verde sin cambios en migraciones Flyway ni en el frontend
- [x] 5.2 Verificar con grep que ningún paquete de `gym/application` ni de `gym/domain` importa infraestructura web/Spring Data y que `GymJpaRepository` solo se referencia desde `gym/adapter/out/persistence` y desde tests

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
