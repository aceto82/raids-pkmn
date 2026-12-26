# Tasks

## 1. Migración a ProblemDetail

- [x] 1.1 Revisar los skills aplicables antes de escribir código (`java-springboot`, `api-and-interface-design` en `.agents/skills/`) y verificar la versión de `springdoc-openapi-starter-webmvc-ui` compatible con Spring Boot 4 / Framework 7 contra su documentación oficial antes de fijarla
- [x] 1.2 Reescribir `GlobalExceptionHandler` para devolver `ProblemDetail` (vía `ProblemDetail.forStatusAndDetail`) en los 13 handlers, manteniendo códigos HTTP y mensajes, y eliminar `ErrorResponse` y sus usos; verificar que el proyecto compila con `./mvnw compile`
- [x] 1.3 Añadir la extensión `errors` (lista de `{field, message}` con todas las violaciones) a los 3 handlers de validación, manteniendo `detail` como primer mensaje; verificar con un test de validación múltiple que `errors` contiene todas las violaciones
- [x] 1.4 Adaptar `GlobalExceptionHandlerTest` y cualquier test de controllers que aserte cuerpos de error a la nueva forma (`status()`/`detail()`/`errors`); verificar que los tests afectados pasan con `./mvnw -Dtest=GlobalExceptionHandlerTest test`

## 2. Frontend

- [x] 2.1 Cambiar `raid-form` y `gym-form` para leer `error.detail` en vez de `error.message` (eliminando el fallback innecesario en `gym-form`); verificar que los specs de ambos componentes pasan con `pnpm test` (o el runner configurado) en `frontend/`

## 3. Documentación OpenAPI

- [x] 3.1 Añadir `springdoc-openapi-starter-webmvc-ui` a `backend/pom.xml` con la versión verificada en 1.1; verificar que `./mvnw compile` pasa y que la aplicación arranca sin errores
- [x] 3.2 Añadir la excepción `permitAll` para `/v3/api-docs`, `/swagger-ui/**` y `/swagger-ui.html` en `KeycloakSecurityConfig` (antes de la regla de la API) y un test que confirme docs accesibles sin sesión y `/api/**` protegido; verificar que el test de seguridad pasa
- [x] 3.3 Verificar contra la aplicación en marcha que `GET /v3/api-docs` devuelve el documento con los 5 controladores y que `/swagger-ui` carga; anotar con `@Operation`/`@Schema` solo los endpoints cuya documentación generada quede incompleta (p. ej. el stream SSE)

## 4. Verificación integral

- [x] 4.1 Ejecutar la suite completa del backend con `./mvnw test` y verificar que pasa incluyendo el gate de cobertura
- [x] 4.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 4.3 Confirmar con `git diff --stat` que el cambio no toca migraciones ni endpoints de la API (mismos paths y métodos) más allá de la forma del cuerpo de error

## Workflow follow-up

- Sincronizar los deltas de `api-error-handling` y `api-documentation` y archivar el change al cerrar la implementación (fuera del alcance de las tareas de apply).
