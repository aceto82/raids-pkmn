# Proposal

## Why

La revisión del 2026-12-18 (`revisiones/2026-12-18-informe-revision.md`) dejó cuatro
hallazgos abiertos en el backend: ausencia de Spring Actuator (ni health check ni
métricas para despliegue o sondeo por proxies), virtual threads sin habilitar pese a
que AGENTS.md los menciona, un javadoc huérfano en `GlobalExceptionHandler` y la falta
de handlers para 403 y 500, que hoy no devuelven la shape `ErrorResponse` que usa el
resto de la API. El 403 no es teórico: `RaidService.delete` lanza
`AccessDeniedException` para usuarios que no son el creador y el mensaje se pierde.
Cerrar estos puntos prepara el backend para el despliegue y unifica el contrato de
errores antes de que el proyecto crezca.

## What Changes

- Añadir `spring-boot-starter-actuator` y exponer únicamente el endpoint de health
  (con liveness/readiness probes) **sin autenticación** para que la infraestructura
  pueda sondear el servicio; el resto de endpoints de Actuator (metrics, info, etc.)
  permanecen autenticados o directamente no expuestos.
- Habilitar virtual threads (`spring.threads.virtual.enabled: true` en
  `application.yml`) y usar un thread virtual para el refresco asíncrono del catálogo
  Pokémon en `PokemonDataLoader` (hoy un `new Thread` de plataforma).
- Añadir a `GlobalExceptionHandler` un handler de `AccessDeniedException` (403 con
  `ErrorResponse` y el mensaje real de la excepción) y uno genérico de `Exception`
  (500 con mensaje genérico, log del error real en servidor y sin filtrar detalles
  internos — coherente con el diseño D7 ya documentado en la clase).
- Mover el javadoc huérfano de `GlobalExceptionHandler.java:97-98`
  ("Validaciones de negocio de raids…") a su handler real, `handleInvalidRaidRequest`.
- Tests: shape `ErrorResponse` del 403 en los tests del controller de raids, test del
  500 genérico y test del health endpoint accesible sin sesión.

## Capabilities

### New Capabilities
- `api-error-handling`: contrato de las respuestas de error de la API — todo error
  expuesto por la API responde con la shape `ErrorResponse` (`{status, message}`),
  incluidos los errores de acceso denegado (403) y los errores inesperados (500, con
  mensaje genérico que no filtra detalles internos).
- `backend-observability`: endpoints operativos del backend — el health check está
  disponible sin autenticación para el sondeo de infraestructura (proxy, load
  balancer, orquestador) y el resto de la superficie de Actuator queda protegida por
  la sesión autenticada o no expuesta.

### Modified Capabilities

Ninguna. El requirement `raid-service` "Eliminar raid por su creador" ya exige que
los demás usuarios reciban un error de acceso denegado; la forma concreta de esa
respuesta (403 + `ErrorResponse`) la posee la capability nueva `api-error-handling`,
así que no se duplica el contrato en dos specs. Las virtual threads no cambian
comportamiento observable (son tuning de runtime) y la configuración de Actuator no
altera ningún requirement existente de `backend-api-security`: la superficie
unauthenticated se limita al health probe y se documenta en el design.

## Impact

- `backend/pom.xml`: nueva dependencia `spring-boot-starter-actuator`.
- `backend/src/main/resources/application.yml`: sección `management.*` y
  `spring.threads.virtual.enabled: true`.
- `backend/src/main/java/com/raids/pkmn/security/KeycloakSecurityConfig.java`:
  matcher que permite `/actuator/health/**` sin sesión (hoy `anyRequest()` exige
  autenticación y el entry point solo devuelve 401 para `/api/**`; el resto recibiría
  un 302 al login de Keycloak, inútil para sondas).
- `backend/src/main/java/com/raids/pkmn/shared/web/GlobalExceptionHandler.java`: dos
  handlers nuevos (`AccessDeniedException`, `Exception`) y movimiento del javadoc.
- `backend/src/main/java/com/raids/pkmn/pokemon/data/PokemonDataLoader.java`: el
  thread de refresco pasa a virtual.
- Tests: `RaidControllerTest` (shape del 403), test del handler genérico (500) y test
  de seguridad del health endpoint.
- Sin cambios breaking para el frontend: el 403 y el 500 pasan de body default de
  Boot a `ErrorResponse`; el frontend no lee `message` en esas rutas hoy (snackbars
  genéricos) y el resto de errores ya devolvía `ErrorResponse`.