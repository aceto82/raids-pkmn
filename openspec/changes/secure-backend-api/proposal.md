# Proposal

## Why
The current backend API exposes all endpoints without authentication, exposing sensitive data and allowing unauthorized manipulation of raid information. Securing the API with Keycloak will protect resources, enforce user roles, and reduce the attack surface.

## What Changes
- Add Keycloak Spring Security configuration.
- Secure all existing REST endpoints under `/api/v1/**`.
- Update application configuration to use Keycloak realm and client details from environment variables.
- Add unit and integration tests for authentication.
- Update Docker Compose to expose Keycloak and configure the backend to connect.
- Document security requirements and configuration.

## Capabilities
### New Capabilities
- **backend-api-security**: Introduces authentication and role‑based access to all API endpoints.

### Modified Capabilities
- **gym-service**: Adds security requirement that all gym-service endpoints require authenticated access via Keycloak.

## Impact
- Code changes in `backend/src/main/java` to add security configuration and annotations.
- Update `application.yml` (or `application.properties`) to include Keycloak settings.
- Docker Compose modifications to add Keycloak service and set environment variables.
- Tests under `backend/src/test/java` for authenticated access.
