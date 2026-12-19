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
El sistema SHALL NOT servir a clientes sin sesión autenticada endpoints operativos
distintos del health check (p. ej. métricas, información de build o variables de
entorno). Los endpoints operativos que se expongan más allá del health SHALL requerir
una sesión autenticada.

#### Scenario: Métricas sin sesión
- **WHEN** un cliente sin sesión autenticada consulta un endpoint operativo distinto del health check
- **THEN** no recibe datos operativos del servicio (la respuesta no es 200 con métricas ni configuración interna)