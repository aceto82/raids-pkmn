# Design

## Context
The backend uses Spring Boot 4 and a single microservice (`gym-service`) exposing REST endpoints for gym data. Currently, these endpoints are public with no authentication. Keycloak is already configured in the project via environment variables, but the backend lacks the Spring Security integration to enforce authentication.

## Goals / Non-Goals
**Goals:**
- Integrate Keycloak Spring Security into the backend.
- Secure all `/api/v1/**` endpoints.
- Preserve existing business logic and data flow.
- Provide clear testing and documentation.

**Non-Goals:**
- Introduce a new authentication provider.
- Refactor the domain model or persistence layer.

## Decisions
1. **Use Keycloak Spring Security adapter** – the project already has Keycloak config in `.env`; the adapter provides JWT validation and role mapping.
2. **Global method security** – annotate controllers or use `@PreAuthorize` to enforce roles, keeping the security declarative.
3. **Configuration via `application.yml`** – environment variables will be mapped to Keycloak properties.
4. **Keep existing `docker-compose.yml`** – add Keycloak service and expose required ports, but do not change existing services.

## Risks / Trade-offs
- **Risk:** Misconfiguration of Keycloak may expose endpoints; mitigated by unit tests and integration tests.
- **Risk:** Performance impact of security checks; negligible for current traffic.
- **Trade-off:** Requires developers to understand JWT claims; mitigated by clear docs.
