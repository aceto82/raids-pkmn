# Proposal

## Why

El informe de revisión backend de 2026-12-23 (hallazgo P3) detectó que la API no
documenta su contrato (sin OpenAPI) y que los errores responden con un formato
propio `{status, message}` en vez del estándar `ProblemDetail` (RFC 9457);
además, `GlobalExceptionHandler` devuelve solo el primer error de validación,
obligando al usuario a corregir de uno en uno. Estandarizar el formato de error
y publicar la documentación OpenAPI reduce la fricción para el frontend y para
cualquier cliente futuro.

## What Changes

- **Migración a `ProblemDetail` (BREAKING)**: `GlobalExceptionHandler` deja de
  devolver `ErrorResponse {status, message}` y responde con
  `org.springframework.http.ProblemDetail` (RFC 9457): `status`, `detail`
  (primer mensaje, como hoy) y `title`. `ErrorResponse` se elimina. Los
  códigos HTTP y los mensajes se mantienen.
- **Errores de validación completos**: los handlers de validación
  (`MethodArgumentNotValidException`, `HandlerMethodValidationException` y
  `ConstraintViolationException`) añaden al `ProblemDetail` la extensión
  `errors`: lista de `{field, message}` con todas las violaciones, en vez de
  quedarse en el primer error.
- **Documentación OpenAPI**: se añade `springdoc-openapi` (starter webmvc +
  UI) para publicar `/v3/api-docs` (JSON) y `/swagger-ui`, generados desde los
  controllers y tipos de la API. Los endpoints de documentación quedan
  `permitAll` (misma excepción que `/actuator/health`); la API sigue
  autenticada.
- **Frontend**: `gym-form` y `raid-form` leen `detail` en vez de `message` en
  el cuerpo de error (el primero ya tiene ese fallback).
- Sin cambios de comportamiento funcional de la API más allá de la forma del
  cuerpo de error; los tests de `GlobalExceptionHandler` y de los controllers
  se actualizan a la nueva forma.

## Capabilities

### New Capabilities

- `api-documentation`: publicación y acceso a la documentación OpenAPI de la
  API (documento JSON y UI), y su visibilidad sin autenticación.

### Modified Capabilities

- `api-error-handling`: la forma estándar de error pasa de `{status, message}`
  a `ProblemDetail` (RFC 9457) con `detail` y, en validación, la extensión
  `errors` con todas las violaciones; los escenarios de 404/400/403/500 se
  reescriben sobre la nueva forma.

## Impact

- Backend: `backend/pom.xml` (dependencia springdoc, versión compatible con
  Spring Boot 4 a verificar), `GlobalExceptionHandler`, eliminación de
  `ErrorResponse`, `KeycloakSecurityConfig` (excepción `permitAll` para docs),
  y tests (`GlobalExceptionHandlerTest`, controller tests que aserten cuerpos
  de error).
- Frontend: dos formularios (`gym-form`, `raid-form`).
- No hay cambios de base de datos, migraciones ni de endpoints de la API
  (mismos paths y métodos). La respuesta de error cambia de forma: cualquier
  consumidor que lea `message` debe pasar a `detail`.
