# Design

## Context

Ver `proposal.md` (Why). Estado actual relevante: Actuator expone solo `health`
(`show-details: never`, probes activas) en el puerto de la aplicación y
`KeycloakSecurityConfig` lo permite sin sesión; no hay registry Prometheus, ni
`logging.*` en `application.yml`, ni `requestId`/MDC. El SSE es in-memory en
`RaidEventStreamRegistry` (`CopyOnWriteArrayList` + `AtomicInteger`, límite 500,
cola 32). En producción el puerto `8080` del backend no se publica al host y nginx
solo proxea `/api`, `/oauth2` y `/logout`. El despliegue de desarrollo corre el
backend con `dev.sh` en `localhost`, sin compose.

## Goals / Non-Goals

**Goals:**

- Métricas Prometheus scrapeables desde la red interna, sin exponerlas al host ni
  al origen público.
- Correlación de petición: un `requestId` presente en la respuesta y en los logs
  de esa petición.
- Logs de consola en JSON estructurado, parseables sin dependencia nueva.
- Métricas propias del SSE (suscriptores y evicciones) que anticipen la salida
  de memoria.

**Non-Goals:**

- Tracing distribuido (OpenTelemetry, collector, backend de traces).
- Dashboard/Grafana, alertas y agregación de logs (Loki/ELK).
- Propagación del `requestId` desde el frontend: el backend reusa un header válido
  entrante, así que queda habilitada sin tocar Angular.
- Cambios de API ni de comportamiento de negocio.

## Decisions

### D1. Puerto de management interno (9000) para health y prometheus

`management.server.port: 9000`, `management.endpoints.web.exposure.include:
health,prometheus`, manteniendo `show-details: never` y probes. El
`HEALTHCHECK` del Dockerfile pasa a sondear `127.0.0.1:9000/actuator/health`.
Se añaden matchers `permitAll` para `/actuator/health/**` y
`/actuator/prometheus` en `KeycloakSecurityConfig`; la implementación debe
verificar con tests que en el puerto de management responden sin sesión y que en
`8080` esos endpoints no se sirven (incluso si la cadena de seguridad no se
aplica al puerto de management, la exposición solo existe ahí).

- Alternativa descartada: mismo `8080` con `permitAll` — depende de que `8080`
  nunca se publique ni nginx lo proxee; el puerto separado hace la frontera
  explícita y el coste es bajo.
- Alternativa descartada: basic auth dedicado al scrape — credencial extra que
  gestionar/rotar en un proyecto con auth solo OAuth2-login; la red interna de
  Docker ya es la frontera.

### D2. Registry Prometheus sin configuración adicional

Dependencia `micrometer-registry-prometheus` (versión gestionada por Boot 4).
Las métricas HTTP/JVM/GC/Hikari vienen de Micrometer; no se añaden tags de alta
cardinalidad (nada de ids de usuario, gym o raid en etiquetas).

### D3. Filtro de requestId con MDC

Filtro servlet `OncePerRequestFilter` (precedencia máxima, registrado antes que
seguridad para cubrir también errores de auth) que:

- Lee `X-Request-Id`; si es válido (1-128 caracteres alfanuméricos, `-`, `_` o
  `.`), lo reusa; si falta o es inválido, genera `UUID.randomUUID()`.
- Lo escribe en la respuesta (`X-Request-Id`) y en el MDC con clave `requestId`.
- Limpia el MDC en `finally`, imprescindible con virtual threads.

La limpieza evita que un `requestId` de una petición contamine la siguiente en
el mismo thread virtual.

### D4. Logging estructurado con el formato integrado de Boot 4

`logging.structured.format.console: logstash` en `application.yml`: JSON en
consola sin `logback.xml` ni dependencia de encoder. El MDC queda incluido en el
registro; los tests de integración verifican que la línea JSON contiene el
`requestId` de la petición. No se registran secretos ni datos personales en logs
(ya no se hacen hoy).

### D5. Métricas SSE desde el registro in-memory

`RaidEventStreamRegistry` recibe `MeterRegistry` y registra un gauge sobre el
`AtomicInteger` ya existente (`subscriberCount`) y un contador de evicciones
incrementado en el punto único de evicción (si hay varios sitios, en cada uno).
Nombres en estilo Micrometer (`raids.sse.subscribers`, `raids.sse.evictions`).
Los logs del escritor SSE corren en threads virtuales ajenos al filtro, por lo
que no heredan el MDC de la conexión: se acepta como limitación documentada.

### D6. Servicio Prometheus solo en producción

`docker-compose.prod.yml` suma `prometheus` (`prom/prometheus`, configuración en
`prometheus/prometheus.yml` montada `ro`, scrape `backend:9000` cada 15s,
volumen `prometheus-data`, `depends_on: backend: service_healthy`). Sin
`ports:`: la UI queda sin publicar. Desarrollo no suma scraper.

## Risks / Trade-offs

- [Puerto de management publicado por error en un futuro] → Mitigación: compose
  sin `ports:` para `9000` y para la UI de Prometheus; documentado en el design y
  en la spec.
- [La cadena de seguridad no se aplica al puerto de management] → Mitigación:
  tests de integración que golpean el puerto de management y confirman
  `permitAll` solo en health/prometheus y no-exposición en `8080`.
- [Fuga de MDC entre peticiones en virtual threads] → Mitigación: limpieza en
  `finally` y test que verifica que una segunda petición sin header no hereda el
  `requestId` anterior.
- [Cardinalidad en métricas] → Mitigación: sin etiquetas por entidad; solo
  contadores/gauges agregados.
- [HEALTHCHECK desincronizado con el puerto nuevo] → Mitigación: Dockerfile y
  `application.yml` cambian en el mismo commit; si la sonda falla, el
  `depends_on: service_healthy` de frontend lo detecta antes de levantar la SPA.

## Migration Plan

1. Desplegar backend con el puerto de management y el `HEALTHCHECK` nuevo
   (cambios atómicos: si uno falla, el contenedor no pasa healthy).
2. Añadir el servicio `prometheus` al compose de producción y levantar el stack.
3. Rollback: revertir backend y compose juntos; no hay migración de datos ni
   cambios de API que revertir.
