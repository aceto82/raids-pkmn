# Spec Delta

## Purpose
Modificar el gym-service existente para asegurar sus endpoints con autenticación de Keycloak.

## ADDED Requirements

### Requirement: Endpoints de API asegurados
El sistema SHALL requerir que todos los endpoints del gym-service sean accedidos solo por usuarios autenticados vía Keycloak.

#### Scenario: Acceder a la lista de gyms requiere autenticación
- **WHEN** un cliente no autenticado realiza `GET /api/v1/gyms`
- **THEN** el sistema SHALL responder con HTTP 401 Unauthorized.

#### Scenario: Acceder a la lista de gyms con autenticación
- **WHEN** un cliente autenticado realiza `GET /api/v1/gyms`
- **THEN** el sistema SHALL responder con HTTP 200 y la lista de gyms.

#### Scenario: Acceder a los detalles de un gym requiere autenticación
- **WHEN** un cliente no autenticado realiza `GET /api/v1/gyms/1`
- **THEN** el sistema SHALL responder con HTTP 401 Unauthorized.

#### Scenario: Acceder a los detalles de un gym con autenticación
- **WHEN** un cliente autenticado realiza `GET /api/v1/gyms/1`
- **THEN** el sistema SHALL responder con HTTP 200 y los detalles del gym.