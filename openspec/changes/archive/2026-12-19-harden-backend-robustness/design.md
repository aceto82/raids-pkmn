# Design

## Context

Ver `proposal.md` (Why) para la motivación. Estado actual verificado en el código:

- `KeycloakSecurityConfig` aplica `anyRequest().authenticated()` y su
  `DelegatingAuthenticationEntryPoint` solo devuelve 401 para `/api/**`; cualquier
  otra ruta sin sesión recibe 302 al login de Keycloak. Hoy no hay dependencia de
  Actuator ni sección `management` en `application.yml`.
- `GlobalExceptionHandler` (paquete `shared/web`) tiene handlers explícitos para 404,
  400 (body, params, constraint), 409 (límite de raids) y 400 (validaciones de raid),
  todos con la shape `ErrorResponse{status, message}` del paquete `shared/response`.
  Su javadoc ya documenta el diseño D7: no hay handler genérico de
  `IllegalArgumentException` porque una excepción inesperada debe ser 500 sin filtrar
  el mensaje interno. No hay handler de `AccessDeniedException` ni de `Exception`.
- `RaidService.delete` lanza `AccessDeniedException` para no-creadores; hoy esa
  excepción escapa del `DispatcherServlet`, la atrapa `ExceptionTranslationFilter` y
  el cliente recibe un 403 sin la shape `ErrorResponse` (el mensaje se pierde).
- `spring.threads.virtual.enabled` no está en `application.yml`. Verificado contra el
  jar de Spring Boot 4.1.1 (versión del proyecto): la propiedad existe y su default es
  `false`. `PokemonDataLoader` lanza el refresco del catálogo con un `new Thread` de
  plataforma; el heartbeat SSE es `@Scheduled` (pool aparte, ajeno a este cambio).
- No existen tests dedicados a `GlobalExceptionHandler`; los shape-tests viven en los
  controller tests (`RaidControllerTest` afirma `isForbidden()` sin comprobar body).

## Goals / Non-Goals

**Goals:**
- Unificar el contrato de errores: 403 y 500 con la shape `ErrorResponse` (specs
  `api-error-handling`).
- Health check sondeable sin sesión y resto de la superficie de Actuator no pública
  (spec `backend-observability`).
- Habilitar virtual threads y alinear el thread de refresco del catálogo.

**Non-Goals:**
- No se exponen métricas ni `info` todavía (no hay consumidor; la capability
  `backend-observability` podrá absorberlo detrás de autenticación en el futuro).
- No se containeriza el backend ni se cablea healthchecks en `docker-compose.yml`
  (hoy el backend ni siquiera está compose-izado; pendiente separado).
- No se toca el resto de handlers existentes ni los specs de features.
- Las virtual threads son tuning de runtime: no hay requirement de spec asociado.

## Decisions

### D1 — Actuator: exponer solo `health`, público y sin detalles

- Dependencia `spring-boot-starter-actuator` y en `application.yml`:
  `management.endpoints.web.exposure.include: health`,
  `management.endpoint.health.show-details: never` (explícito, no delegado al
  default) y `management.endpoint.health.probes.enabled: true` para que liveness y
  readiness (`/actuator/health/liveness|readiness`) funcionen con orquestadores;
  ambas caen bajo el mismo matcher de health.
- En `KeycloakSecurityConfig`: permitir `/actuator/health` y `/actuator/health/**`
  sin sesión (`permitAll` con `PathPatternRequestMatcher`, coherente con el estilo
  actual de la clase) **antes** de `anyRequest().authenticated()`. Sin esto, la sonda
  recibiría 302 al login (inútil) y con él, el entry point no debería cambiar: el
  401 para `/api/**` se mantiene.
- Alternativa considerada: exponer también `metrics` detrás de sesión. Rechazada por
  ahora: sin consumidor, y ampliaría la superficie autenticada innecesariamente.
  Superficie pública resultante: solo estado agregado UP/DOWN (sin detalles de
  componentes), aceptable bajo el modelo de amenaza vigente. **Disparador para
  revisitar**: exponer detalles de health o desplegar cross-site — en ese caso el
  health deja de ser público o se endurece.

### D2 — Handlers de error: 403 dedicado + catch-all con guarda de status

- `@ExceptionHandler(AccessDeniedException.class)` → 403 + `ErrorResponse` con el
  mensaje real de la excepción. El mensaje es controlado por la aplicación ("Solo el
  creador de la raid puede eliminarla") y no sensible, a diferencia de los mensajes
  internos de excepciones inesperadas.
- `@ExceptionHandler(Exception.class)` → 500 + `ErrorResponse` con mensaje genérico
  ("Error interno del servidor") y `log.error` de la excepción real. Coherente con el
  diseño D7 ya documentado en la clase: nunca `ex.getMessage()` en la respuesta.
- **Guarda de status para excepciones de framework**: un catch-all puro sitúa el
  `ExceptionHandlerExceptionResolver` por delante del `DefaultHandlerExceptionResolver`
  y del `ResponseStatusExceptionResolver`, de modo que excepciones de framework que
  hoy producen 4xx (ruta inexistente → 404, método no permitido → 405, JSON malformado
  → 400, tipo de parámetro inválido → 400…) caerían en el 500 genérico. Para evitarlo,
  el handler genérico preserva el status cuando la excepción implementa
  `org.springframework.web.ErrorResponse` (interfaz de Spring 6 que implementan las
  excepciones de framework con status propio) y responde con la shape `ErrorResponse`
  y un mensaje genérico acorde a la clase de status (4xx → mensaje de petición no
  válida; el resto → 500 genérico). Así 404/405/415 siguen siendo 404/405/415 y
  además ganan la shape estándar.
- Alternativa considerada: shaping vía `ErrorController` custom en `/error`.
  Rechazada: parte la lógica de errores entre el advice y el controller de errores, y
  no resolvería el 403 con mensaje (el `sendError` del `AccessDeniedHandler` no
  transporta el mensaje). El advice sigue siendo el hub único de errores.
- El javadoc de la clase se actualiza para reflejar los nuevos handlers (y el huérfano
  se mueve a `handleInvalidRaidRequest`, punto 6 del informe — cosmético, va en las
  mismas tareas).

### D3 — Virtual threads

- `spring.threads.virtual.enabled: true` en `application.yml` (única fuente de
  configuración del backend, según el spec `project-structure`).
- `PokemonDataLoader`: el refresco asíncrono pasa de `new Thread(...)` a
  `Thread.ofVirtual()` (los threads virtuales son daemon por naturaleza; se conserva
  el nombre descriptivo y el comportamiento single-flight de hoy).
- El heartbeat SSE (`@Scheduled`) y los tests no requieren cambios: el modo de
  threads virtuales de Tomcat es transparente para MockMvc y Testcontainers.

## Risks / Trade-offs

- [Catch-all en el advice] → Mitigado con la guarda D2; sin ella, rutas inexistentes
  devolverían 500 en vez de 404.
- [Pinning de threads virtuales en JDK 21 por bloques `synchronized` con I/O] →
  riesgo bajo en este código (sin `synchronized` con E/S en el hot path; el driver
  PostgreSQL no padece). Si apareciera, `jcmd Thread_dump` lo revela.
- [Health público] → expone solo UP/DOWN sin detalles; un atacante solo puede
  inferir disponibilidad. Aceptado; ver disparador en D1.
- [Health con BD caída devuelve 503 DOWN] → comportamiento correcto y deseable para
  sondas; los tests de integración usan Testcontainers, así que el health de test
  sigue siendo UP.
- [Cambio de shape del 500/403] → el frontend no lee `message` en esas rutas hoy
  (snackbars genéricos), así que no hay ruptura observable; es una mejora de contrato.

## Migration Plan

Sin cambios de esquema ni de datos. Deploy normal: la nueva dependencia y la
configuración viajan en el mismo artefacto. Rollback: revertir el commit (la
configuración de Actuator y virtual threads son declarativas).

## Open Questions

- Si en el futuro se quieren métricas (Micrometer/Prometheus), se añadirán detrás de
  sesión autenticada bajo la capability `backend-observability`; no bloquea este
  cambio.