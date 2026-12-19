# Tasks

## 1. Autorización: eliminar `@PreAuthorize` redundante

- [x] 1.1 Quitar las 9 anotaciones `@PreAuthorize("isAuthenticated()")` y sus imports
      de `GymController`, `PokemonController`, `RaidController` y `LevelController`,
      dejando `anyRequest().authenticated()` como única fuente de verdad. Verificación:
      `grep -rn "PreAuthorize" src/main` no devuelve nada y `mvn -q test` pasa (la
      autenticación sigue impuesta por la filter chain; `KeycloakSecurityConfigTest`
      cubre el 401 de requests sin sesión).

## 2. Logout restringido a POST

- [x] 2.1 Backend: cambiar el `logoutRequestMatcher` de `KeycloakSecurityConfig` para
      que solo case POST `/logout` y ampliar `csrf.ignoringRequestMatchers` para
      incluir `/logout` (comentario con la premisa SameSite=Lax / same-site).
      Actualizar `KeycloakSecurityConfigTest`: los 2 tests de logout pasan de
      `get("/logout")` a `post("/logout")` y se añade un test de que GET `/logout` no
      invalida la sesión (spec delta: "GET request does not terminate the session").
      Verificación: `mvn -q test -Dtest=KeycloakSecurityConfigTest` en verde.
- [x] 2.2 Frontend: en `header.component.ts`, sustituir `window.location.href` por un
      form POST oculto hacia `${environment.backendUrl}/logout` que preserve la
      navegación de primer nivel (SLO con Keycloak). Verificación: `pnpm build` en
      verde y prueba manual E2E del cierre de sesión (pedir al usuario el usuario y la
      contraseña de Keycloak con los que autenticarse; no usar credenciales asumidas).

## 3. Limpieza de retención sin barrido en el arranque

- [x] 3.1 Añadir `initialDelay = ONE_HOUR_MILLIS` al `@Scheduled` de `RaidCleanupJob`.
      Verificación: `mvn -q compile` y revisión de la anotación (sin test dedicado: el
      comportamiento de borrado ya se prueba en `RaidServiceTest.cleanupExpired*`).

## 4. `RaidEvent` como sealed interface

- [x] 4.1 Convertir `RaidEvent` de `record(String type, Object data)` a
      `sealed interface` con las variantes `Created`, `AttendanceChanged` y `Deleted`
      (records), conservando las factorías estáticas `created`/`attendanceChanged`/
      `deleted` y los accessores `type()`/`data()`; `AttendanceChanged.data()` y
      `Deleted.data()` devuelven `this` para mantener el JSON idéntico a los payloads
      actuales. `RaidEventStreamRegistry` no debe cambiar. Verificación:
      `mvn -q test -Dtest='RaidEventStreamRegistryTest,RaidServiceTest'` en verde con
      las aserciones de `data()`/`type()` actualizadas a las nuevas variantes.

## 5. Dependencias: quitar `spring-data-commons` explícito

- [x] 5.1 Eliminar la dependencia `spring-data-commons` de `pom.xml` (llega vía
      `spring-boot-starter-data-jpa`). Verificación: `mvn -q compile` resuelve `Page`,
      `Pageable`, `PageableExecutionUtils` y `Specification` sin la declaración.

## 6. Verificación de integración

- [x] 6.1 Suite completa y calidad: `mvn -q verify` en `backend/` y, en `frontend/`,
      `pnpm format:check`, `pnpm lint` y `pnpm build` en verde. Prueba manual del
      flujo de logout E2E (autenticación con credenciales proporcionadas por el
      usuario) confirmando single sign-out y retorno al frontend.