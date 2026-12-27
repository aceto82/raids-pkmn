# Spec Delta

## MODIFIED Requirements

### Requirement: Roles de realm de Keycloak en la sesión
El sistema SHALL reconocer los roles de realm de Keycloak (`ROLE_ADMIN`,
`ROLE_USER`) de la sesión autenticada y SHALL aplicarlos como
autoridades de autorización usando el nombre del rol tal cual, sin añadir
prefijos. Un usuario sin rol `ROLE_ADMIN` SHALL actuar como usuario común.

#### Scenario: Sesión con rol admin
- **WHEN** un usuario autenticado con el rol de realm `ROLE_ADMIN` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL aceptar la petición y procesarla

#### Scenario: Sesión sin rol admin en endpoint de administrador
- **WHEN** un usuario autenticado sin el rol de realm `ROLE_ADMIN` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL responder con HTTP 403 Forbidden

#### Scenario: Rol asignado fuera de la sesión
- **WHEN** un usuario autenticado no tiene asignado ningún rol de realm en Keycloak
- **THEN** el sistema SHALL tratarlo como usuario común y SHALL no concederle acceso a endpoints de administrador
