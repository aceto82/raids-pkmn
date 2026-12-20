# Proposal

## Why

Proporcionar una solución de despliegue automatizada para Keycloak con un backend PostgreSQL persistente, simplificando el desarrollo local y los entornos de CI.

## What Changes

- Añadir un archivo `docker-compose.yml` que define los servicios Keycloak y PostgreSQL con la configuración adecuada.

## Capabilities

### New Capabilities
- `deployment/keycloak-docker-compose`: Define la configuración de Docker Compose para desplegar Keycloak con PostgreSQL.

### Modified Capabilities

- Ninguna

## Impact

- Los scripts de despliegue existentes o los workflows de CI pueden necesitar referenciar el nuevo archivo compose.
- No se requieren cambios de código; este change añade configuración de infraestructura.