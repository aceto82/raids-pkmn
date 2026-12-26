# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el repo:

- `backend/pom.xml` (Spring Boot 4, Java 21) no declara springdoc ni ningún
  generador de OpenAPI. La API expone 5 controladores bajo `/api/v1/**`
  (gyms, pokemons, raids, levels, me) más el stream SSE de raids.
- `GlobalExceptionHandler` (225 líneas) centraliza 13 handlers que devuelven
  `ResponseEntity<ErrorResponse>` con el record `{status, message}` de
  `shared/response`. Los 3 handlers de validación (`MethodArgumentNotValid`,
  `HandlerMethodValidation`, `ConstraintViolation`) toman solo el primer
  error con `findFirst()`.
- La seguridad (`KeycloakSecurityConfig`) solo permite sin autenticación
  `/actuator/health/**`; el resto requiere login OIDC.
- El frontend lee el cuerpo de error en dos formularios: `gym-form` (primero
  `error.message`, con fallback a `error.detail`) y `raid-form` (solo
  `error.message`). El resto de la app usa mensajes genéricos propios.
- La spec `api-error-handling` codifica el contrato `{status, message}`.

## Goals / Non-Goals

**Goals:**

- Responder errores con `ProblemDetail` (RFC 9457) sin cambiar códigos HTTP
  ni mensajes, y exponer en validación todas las violaciones.
- Publicar la documentación OpenAPI generada desde el código, accesible sin
  autenticación, sin abrir la API.
- Mantener la suite en verde adaptando los tests a la nueva forma de error.

**Non-Goals:**

- Anotar exhaustivamente los controllers con `@Operation`/`@Schema`: la
  documentación se genera desde firmas y tipos existentes; se añaden
  anotaciones solo si la generación queda incompleta para algún endpoint.
- Autenticación desde la UI de springdoc (probar endpoints con token desde
  la UI queda fuera: la documentación se consulta, no se usa como cliente).
- Cambios de comportamiento funcional de la API (mismos endpoints, métodos y
  validaciones).

## Decisions

### 1. `ProblemDetail.forStatusAndDetail` como constructor único

Cada handler construye el cuerpo con
`ProblemDetail.forStatusAndDetail(status, detail)` (fija `title` con la frase
del estado HTTP y `status` con el código) y devuelve
`ResponseEntity.status(status).body(problem)`. `ErrorResponse` se elimina.
Alternativa descartada: construir `ProblemDetail` campo a campo (más código
y riesgo de inconsistencias de `title`).

### 2. Errores de validación: extensión `errors` con record propio

Los 3 handlers de validación reúnen todas las violaciones en una lista de un
record `FieldError(field, message)` (privado al handler o en `shared/web`)
y la adjuntan con `problem.setProperty("errors", List<...>)`; `detail` sigue
siendo el primer mensaje, por lo que el comportamiento observable de los
snackbars no cambia. Para `HandlerMethodValidationException` el campo es el
nombre del parámetro; para `ConstraintViolationException`, el path de la
propiedad (`violation.getPropertyPath()`). Alternativa descartada: concatenar
mensajes en `detail` (sin estructura por campo).

### 3. springdoc con la versión compatible con Boot 4

Se añade `springdoc-openapi-starter-webmvc-ui` sin versión explícita si el
BOM de Boot la gestiona, o con la primera versión de la línea 3.x que declare
soporte para Spring Boot 4 / Framework 7 (verificar contra la documentación
de springdoc al implementar: la línea 2.x solo cubre Boot 3). La generación
se apoya en las firmas de los controllers; se verifica que `/v3/api-docs`
incluya los 5 controladores y que el endpoint SSE (`produces` text/event-stream)
no rompa la generación.

### 4. Excepción `permitAll` acotada a los paths de documentación

En `KeycloakSecurityConfig`, antes de la regla de la API, se añaden
matchers `permitAll` para `/v3/api-docs`, `/swagger-ui/**` y
`/swagger-ui.html`. No se toca la autenticación de `/api/**` ni se introduce
un perfil: la documentación no expone datos ni credenciales.

### 5. Frontend: leer `detail`

`gym-form` pasa a leer `error.detail` (conservando el fallback a `message`
mientras el backend migre, si conviene; en este cambio ambos migran a la
vez, así que el fallback sobra) y `raid-form` cambia `error.message` por
`error.detail`. Los demás componentes ya usan mensajes genéricos y no se
tocan.

## Risks / Trade-offs

- [La versión de springdoc elegida no soporta Boot 4 / Framework 7] →
  Verificar compatibilidad antes de fijar la dependencia y, si la línea 3.x
  no basta, pausar y re-evaluar (no bajar a la línea 2.x).
- [springdoc infiere mal algún endpoint (SSE, paginación, `Page` propio)] →
  Verificar `/v3/api-docs` en la tarea de verificación; anotar solo el
  endpoint afectado si hace falta.
- [Consumidores externos que leen `message` se rompen] → Cambio BREAKING
  declarado; el frontend se actualiza en el mismo change y no hay otros
  clientes conocidos en el repo.
- [Abrir `/swagger-ui/**` expone la estructura de la API] → Aceptado: es la
  documentación del contrato, sin datos ni credenciales; la API sigue
  autenticada (verificado por test de seguridad).

## Migration Plan

Sin migración de datos. El orden de implementación es: (1) handler y
`ProblemDetail`, (2) frontend, (3) springdoc + seguridad, (4) tests y
verificación. Si algo falla, el rollback es revertir el commit: el formato
de error vuelve a `ErrorResponse` y se retira la dependencia de springdoc.
