# Spec Delta

## Purpose
Proporcionar autenticación y control de acceso basado en roles para todos los endpoints de la API del backend usando Keycloak.

## ADDED Requirements

### Requirement: Integración con Keycloak
El sistema SHALL integrar Keycloak como proveedor de autenticación y exigir la validación de JWT en todos los endpoints de la API.

#### Scenario: Autenticación correcta
- **WHEN** una petición incluye un bearer token de Keycloak válido
- **THEN** el sistema SHALL aceptar la petición y procesarla.

#### Scenario: Token inválido o ausente
- **WHEN** una petición no incluye un bearer token de Keycloak válido
- **THEN** el sistema SHALL responder con HTTP 401 Unauthorized.