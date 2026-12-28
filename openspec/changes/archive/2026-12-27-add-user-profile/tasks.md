# Tasks

## 1. Persistencia y dominio

- [x] 1.1 Crear la migración `V8__create_user_profile.sql` con la tabla `user_profile` (`keycloak_subject` PK, `preferred_city`, `team`, `updated_at`) y verificar que Flyway la aplica sin errores en el arranque de la aplicación
- [x] 1.2 Crear el enum de dominio `Team` (RED/YELLOW/BLUE) y el agregado JPA `UserProfile` con `update(city, team)` validando en el dominio (ciudad no vacía si está presente, ≤ 100 caracteres) y `InvalidUserProfileException`; verificar con tests unitarios de dominio que ciudad en blanco o demasiado larga y valores inválidos se rechazan
- [x] 1.3 Crear el puerto `UserProfileRepository` (find/save por `keycloak_subject`) y su adapter `UserProfileJpaRepository` + `UserProfileRepositoryAdapter`; verificar con un test `@DataJpaTest` (Testcontainers, siguiendo el patrón de `gym`/`raid`) que guardar y recuperar por `sub` funciona y que `team` se persiste como `STRING`

## 2. Aplicación

- [x] 2.1 Crear `UpdateUserProfileCommand`, `UserProfileView` y `UserProfileService` (lectura con perfil vacío sin persistir; escritura upsert perezoso con `@Transactional`); verificar con tests de servicio usando un puerto falso que GET no crea registro, el primer PATCH crea y el segundo actualiza, y que un `sub` distinto aísla perfiles
- [x] 2.2 Verificar que `GlobalExceptionHandler` traduce `InvalidUserProfileException` (y los errores de deserialización de `team` inválido) a HTTP 400; si no lo hace, añadir el mapeo y un test que lo cubra

## 3. API web

- [x] 3.1 Crear `UserProfileController` (`GET`/`PATCH /api/v1/users/me`), `UserProfileUpdateRequest`, `UserProfileResponse` y `UserProfileResponseAssembler`, extrayendo el `sub` del `Principal` vía `OidcUser` y mapeando el request validado a `UpdateUserProfileCommand`; verificar con tests `@WebMvcTest` con un `OidcUser` simulado que la identidad sale de la sesión (nunca del body), que `GET` sin perfil devuelve 200 vacío, que `PATCH` crea/actualiza y que ciudad inválida o equipo distinto de `red`/`yellow`/`blue` devuelve 400
- [x] 3.2 Verificar que sin autenticación ambos endpoints devuelven 401 (test web o de seguridad) y que `GET /api/v1/me` y las features existentes quedan sin cambios

## 4. Verificación integral

- [x] 4.1 Ejecutar la suite completa del backend (`mvn test`) y verificar que todo queda en verde, sin regresiones en `raid`, `gym` ni seguridad
- [x] 4.2 Revisar que la documentación OpenAPI generada expone `GET`/`PATCH /api/v1/users/me` y verificarlo consultando el endpoint de documentación

## Workflow follow-up

- Archivar el change tras cumplir los requisitos de revisión del proyecto (`openspec-verify-change` y luego `openspec-archive-change`).
