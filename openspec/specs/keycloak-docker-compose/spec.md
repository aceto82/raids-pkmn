# keycloak-docker-compose Specification

## Purpose
Define la configuración de Docker Compose para desplegar Keycloak con un backend PostgreSQL, facilitando un despliegue local o de CI rápido.

## Requirements

### Requirement: Keycloak docker-compose proporciona los servicios Keycloak y PostgreSQL

El sistema SHALL proporcionar un archivo docker-compose.yml que define los servicios Keycloak y PostgreSQL, con variables de entorno para las credenciales de la base de datos y volúmenes para la persistencia.

#### Scenario: Despliegue correcto de Keycloak con PostgreSQL

- **WHEN** un usuario ejecuta `docker compose up -d` en el directorio que contiene el archivo
- **THEN** el servicio Keycloak arranca y es accesible, y el servicio PostgreSQL está levantado y listo para servir como base de datos para Keycloak