# Tasks

## 1. Puerto de management y exposición de métricas

- [x] 1.1 Añadir `micrometer-registry-prometheus` a `backend/pom.xml` y verificar que `mvn -q dependency:resolve` resuelve sin conflictos de versión
- [x] 1.2 Configurar `management.server.port: 9000` y `include: health,prometheus` en `application.yml`, manteniendo `show-details: never` y probes; verificar arrancando el backend que `/actuator/prometheus` responde en 9000 y no en 8080
- [x] 1.3 Añadir matchers `permitAll` para health y prometheus en `KeycloakSecurityConfig` y actualizar `KeycloakSecurityConfigTest`; verificar que health y prometheus responden sin sesión en el puerto de management y que el resto de Actuator no está expuesto
- [x] 1.4 Actualizar el `HEALTHCHECK` de `backend/Dockerfile` a `127.0.0.1:9000/actuator/health` y verificar que `docker build` + `docker run` marca el contenedor healthy

## 2. requestId correlacionado

- [x] 2.1 Implementar el filtro `X-Request-Id` (reusa válido, genera UUID si falta/inválido, eco en respuesta, MDC `requestId` con limpieza en `finally`, precedencia máxima) y verificar con tests unitarios de filtro que cubren los tres casos y que no hereda el `requestId` de la petición anterior
- [x] 2.2 Verificar con un test de integración que una petición real devuelve `X-Request-Id` en la respuesta y que el log emitido durante la petición lo contiene

## 3. Logging estructurado JSON

- [x] 3.1 Activar `logging.structured.format.console: logstash` en `application.yml` (sin `logback.xml`) y verificar arrancando el backend que las líneas de log son JSON válido que incluye `requestId` cuando hay petición en curso

## 4. Métricas propias del SSE

- [x] 4.1 Registrar en `RaidEventStreamRegistry` (con `MeterRegistry` inyectado) el gauge de suscriptores y el contador de evicciones, incrementando este último en el/los punto(s) de evicción; verificar con tests del registro que el gauge sigue a `subscriberCount` y que una evicción incrementa el contador

## 5. Servicio Prometheus en producción

- [x] 5.1 Crear `prometheus/prometheus.yml` scrapeando `backend:9000` cada 15s y verificar que `promtool check config` lo valida
- [x] 5.2 Añadir el servicio `prometheus` a `docker-compose.prod.yml` (imagen oficial, config `ro`, volumen `prometheus-data`, `depends_on: backend: service_healthy`, sin `ports:`) y verificar con `docker compose -f docker-compose.prod.yml config` que no publica puertos y que el stack levanta con scrapes OK en la UI accesible vía `docker exec`

## 6. Verificación de integración

- [x] 6.1 Ejecutar la suite del backend (`mvn test` en `backend/`) y verificar que todo pasa, incluidos los tests nuevos de management, `requestId` y métricas SSE
- [x] 6.2 Levantar el stack de producción y verificar que el healthcheck pasa, que Prometheus scrapea sin errores y que `/actuator/prometheus` no es alcanzable desde fuera de la red de Docker

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado (spec `backend-observability` fusionada).
