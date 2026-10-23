# Spec Delta

## Purpose
Modify existing gym-service to secure its endpoints with Keycloak authentication.

## ADDED Requirements

### Requirement: Secured API endpoints
The system SHALL require that all endpoints of the gym-service are accessed only by authenticated users via Keycloak.

#### Scenario: Accessing list of gyms requires authentication
- **WHEN** an unauthenticated client performs `GET /api/v1/gyms`
- **THEN** the system SHALL respond with HTTP 401 Unauthorized.

#### Scenario: Accessing list of gyms with authentication
- **WHEN** an authenticated client performs `GET /api/v1/gyms`
- **THEN** the system SHALL respond with HTTP 200 and the list of gyms.

#### Scenario: Accessing gym details requires authentication
- **WHEN** an unauthenticated client performs `GET /api/v1/gyms/1`
- **THEN** the system SHALL respond with HTTP 401 Unauthorized.

#### Scenario: Accessing gym details with authentication
- **WHEN** an authenticated client performs `GET /api/v1/gyms/1`
- **THEN** the system SHALL respond with HTTP 200 and gym details.
