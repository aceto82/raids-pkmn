# backend-observability Specification

## Purpose

Define la superficie operativa del backend: un endpoint de health disponible sin
autenticación para que la infraestructura (proxy, load balancer u orquestador) pueda
sondear el servicio, con el resto de la superficie de observación protegida.

## Requirements

### Requirement: Health check sondeable sin autenticación
El sistema SHALL exponer un endpoint de health que responda a clientes sin sesión
autenticada con el estado agregado del servicio (UP/DOWN), de modo que la
infraestructura pueda sondearlo. La respuesta SHALL NOT incluir detalles internos de
los componentes (base de datos, proveedores externos) ni redirigir al flujo de
autenticación.

#### Scenario: Sondeo sin sesión
- **WHEN** un cliente sin sesión autenticada consulta el endpoint de health
- **THEN** recibe 200 con el estado agregado del servicio y sin detalles internos de componentes

#### Scenario: El sondeo no se desvía al login
- **WHEN** un cliente sin sesión consulta el endpoint de health
- **THEN** la respuesta no es una redirección al proveedor de identidad

### Requirement: El resto de la superficie operativa no es pública
El sistema SHALL NOT servir a clientes fuera de la red interna endpoints operativos
distintos del health check (p. ej. métricas, información de build o variables de
entorno). Los endpoints operativos SHALL residir en un puerto de management no
publicado al host ni proxied por el origen público, de modo que solo sistemas de la
red interna (p. ej. el scraper de métricas) puedan consultarlos.

#### Scenario: Métricas desde la red interna
- **WHEN** un sistema de la red interna consulta el endpoint de métricas del puerto de management
- **THEN** recibe 200 con las métricas del servicio en formato Prometheus

#### Scenario: Métricas sin sesión
- **WHEN** un cliente sin sesión autenticada y fuera de la red interna consulta un endpoint operativo distinto del health check a través del origen público
- **THEN** no recibe datos operativos del servicio (la respuesta no es 200 con métricas ni configuración interna)

#### Scenario: Superficie operativa acotada
- **WHEN** se inspecciona la superficie de endpoints operativos expuesta
- **THEN** solo están expuestos el health check y el endpoint de métricas; el resto (información de build, variables de entorno, etc.) no está expuesto

### Requirement: Métricas Prometheus expuestas
El sistema SHALL exponer métricas en formato Prometheus que incluyan, como mínimo,
peticiones HTTP, JVM y pool de conexiones, y el número de suscriptores SSE
conectados y de suscripciones SSE evictadas.

#### Scenario: Scrape incluye suscriptores SSE
- **WHEN** un scraper consulta el endpoint de métricas con suscriptores SSE conectados
- **THEN** la respuesta incluye el número actual de suscriptores SSE conectados

#### Scenario: Evicción SSE observable
- **WHEN** una suscripción SSE es evictada (conexión caída, cola llena o desconexión)
- **THEN** el contador de evicciones SSE expuesto en métricas se incrementa

### Requirement: RequestId correlacionado por petición
El sistema SHALL asignar un identificador único a cada petición HTTP, reflejarlo en
la respuesta y registrarlo en los logs emitidos durante el procesamiento de esa
petición. Si la petición trae un identificador válido, SHALL reusarlo; en caso
contrario, SHALL generar uno nuevo.

#### Scenario: Petición sin requestId
- **WHEN** una petición llega sin identificador de correlación
- **THEN** el sistema genera uno, lo devuelve en la respuesta y lo incluye en los logs de la petición

#### Scenario: Petición con requestId válido
- **WHEN** una petición llega con un identificador de correlación válido
- **THEN** el sistema reusa ese identificador en la respuesta y en los logs

#### Scenario: Petición con requestId inválido
- **WHEN** una petición llega con un identificador de correlación inválido
- **THEN** el sistema genera uno nuevo y lo usa en la respuesta y en los logs

### Requirement: Logging estructurado en JSON
El sistema SHALL emitir los logs de consola como registros estructurados en JSON
que incluyan, como mínimo, marca de tiempo, nivel, origen y mensaje, y el
identificador de correlación de la petición cuando exista.

#### Scenario: Log parseable con correlación
- **WHEN** el sistema registra un log durante el procesamiento de una petición
- **THEN** la línea de log es un registro JSON válido que incluye el identificador de correlación de la petición

### Requirement: Scrape de métricas en producción
El despliegue de producción SHALL ejecutar un servicio Prometheus que scrapee el
endpoint de métricas del backend y SHALL NOT publicar su interfaz de usuario fuera
del host.

#### Scenario: Prometheus scrapea el backend
- **WHEN** el despliegue de producción está en ejecución
- **THEN** el servicio Prometheus realiza scrapes periódicos del endpoint de métricas del backend

#### Scenario: Interfaz de Prometheus no publicada
- **WHEN** se inspecciona la configuración del despliegue de producción
- **THEN** el puerto de la interfaz de Prometheus no está publicado al host