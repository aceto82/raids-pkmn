# deployment/keycloak-docker-compose Specification

## Purpose
Defines the Docker Compose configuration for deploying Keycloak with a PostgreSQL backend, facilitating quick local or CI deployment.

## Requirements

### Requirement: Keycloak docker-compose provides Keycloak and PostgreSQL services

The system SHALL provide a docker-compose.yml file that defines the Keycloak and PostgreSQL services, with environment variables for database credentials, and volumes for persistence.

#### Scenario: Successful deployment of Keycloak with PostgreSQL

- **WHEN** a user runs `docker compose up -d` in the directory containing the file
- **THEN** the Keycloak service starts and is reachable, and the PostgreSQL service is up and ready to serve as database for Keycloak
