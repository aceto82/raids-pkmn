## Why

Hoy la única superficie operativa del backend es `/actuator/health`: no hay métricas
(Micrometer/Prometheus), los logs salen en texto plano sin correlación por petición y
no existe un `requestId` que una una respuesta, sus errores y los logs que la
generaron. Es aceptable para la instancia única actual, pero antes de escalar — y si
el stream SSE deja de ser in-memory — el servicio quedaría a ciegas ante degradación,
fugas de suscriptores o fallos de dependencias. Conviene exponer métricas, un
`requestId` correlacionado y logs estructurados JSON ahora, mientras el cambio es
pequeño, dejando el tracing distribuido para cuando aparezca una frontera real que
trazar.

## What Changes

- **Métricas Prometheus**: se añade `micrometer-registry-prometheus` y se expone
  `/actuator/prometheus` junto a `health` en un puerto de management interno
  (`9000`), no publicado en `docker-compose.prod.yml` y no proxied por nginx. El
  `HEALTHCHECK` del Dockerfile pasa a sondear el puerto de management.
- **Servicio Prometheus en producción**: se añade un servicio `prometheus` a
  `docker-compose.prod.yml` que scrapea `backend:9000` por la red de Docker, con
  volumen persistente y UI no publicada. Desarrollo no añade scraper (el backend
  corre en `localhost` vía `dev.sh`).
- **Métricas propias mínimas**: gauge de suscriptores SSE conectados y contador de
  evicciones, sobre las métricas automáticas de Micrometer (HTTP, JVM/GC, Hikari).
- **`requestId` correlacionado**: un filtro genera (o valida y reusa) un
  `X-Request-Id`, lo refleja en la respuesta y lo deja en el MDC para que cada log
  de la petición lleve el mismo identificador.
- **Logging estructurado JSON**: se activa el formato estructurado de consola de
  Spring Boot 4 (`logging.structured.format.console`), sin dependencia adicional ni
  `logback.xml`, para que los logs sean parseables por herramientas de agregación.
- **Enmienda de la garantía de no exposición**: la superficie operativa deja de
  exigirse «sesión autenticada» y pasa a exigirse «no publicada ni proxied fuera de
  la red interna». El health público de la aplicación sigue sin detalles internos.
- No se introduce tracing distribuido (OpenTelemetry/collector/backend de traces).

## Capabilities

### New Capabilities

Ninguna: la observabilidad ya tiene una capability durable propia.

### Modified Capabilities

- `backend-observability`: se enmienda el requisito de que el resto de la
  superficie operativa no sea pública (ahora: puerto de management interno no
  publicado ni proxied, con métricas scrapeables por la red interna) y se añaden
  requisitos de métricas Prometheus, `requestId` correlacionado y logging
  estructurado JSON.

## Impact

- Backend: `pom.xml` (nueva dependencia), `application.yml` (puerto de management,
  exposición de endpoints, formato de log), `KeycloakSecurityConfig` (matchers de
  health/prometheus en el puerto de management), un filtro de `requestId` y registro
  de métricas SSE en `RaidEventStreamRegistry`; `backend/Dockerfile` (healthcheck).
- Infraestructura: `docker-compose.prod.yml` (servicio `prometheus` y su volumen).
- Tests: `KeycloakSecurityConfigTest` y tests de contexto/endpoint para el puerto de
  management, el filtro de `requestId` y la exposición de métricas.
- Sin cambios de API para clientes ni de comportamiento de negocio; el único cambio
  observable para clientes es el nuevo header de respuesta `X-Request-Id`.
