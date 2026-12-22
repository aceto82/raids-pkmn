# Spec Delta

## ADDED Requirements

### Requirement: Roles de realm de Keycloak en la sesión
El sistema SHALL reconocer los roles de realm de Keycloak (`admin`, `user`) de la sesión autenticada y SHALL aplicarlos como autoridades de autorización. Un usuario sin rol `admin` SHALL actuar como usuario común.

#### Scenario: Sesión con rol admin
- **WHEN** un usuario autenticado con el rol de realm `admin` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL aceptar la petición y procesarla

#### Scenario: Sesión sin rol admin en endpoint de administrador
- **WHEN** un usuario autenticado sin el rol de realm `admin` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL responder con HTTP 403 Forbidden

#### Scenario: Rol asignado fuera de la sesión
- **WHEN** un usuario autenticado no tiene asignado ningún rol de realm en Keycloak
- **THEN** el sistema SHALL tratarlo como usuario común y SHALL no concederle acceso a endpoints de administrador

### Requirement: Identidad y roles del usuario autenticado
El sistema SHALL exponer, para un usuario autenticado, su identidad y los roles de realm que posee, para que el cliente distinga administradores de usuarios comunes.

#### Scenario: Consultar la identidad autenticada
- **WHEN** un usuario autenticado consulta su identidad
- **THEN** la respuesta es HTTP 200 con su identificador de usuario y la lista de sus roles de realm

#### Scenario: Consultar la identidad sin autenticación
- **WHEN** un cliente no autenticado consulta la identidad
- **THEN** la respuesta es HTTP 401 Unauthorized
