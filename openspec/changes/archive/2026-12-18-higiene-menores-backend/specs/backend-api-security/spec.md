# Spec Delta

## MODIFIED Requirements

### Requirement: Terminación de la sesión de usuario
El sistema SHALL terminar la sesión de usuario autenticada al hacer logout y coordinar
el single sign-out con Keycloak. El endpoint de logout SHALL aceptar solo peticiones POST;
las peticiones GET al endpoint de logout SHALL NOT procesarse como un logout y SHALL NOT
invalidar la sesión, de modo que una sesión no pueda terminarse por una navegación GET
pasiva o accidental (por ejemplo un recurso embebido o un enlace fraudulento).

#### Scenario: Logout
- **WHEN** un usuario autenticado envía una petición POST al endpoint de logout
- **THEN** el sistema SHALL invalidar la sesión y redirigir al user-agent al
  endpoint de logout de Keycloak, coordinando el single sign-out

#### Scenario: Una petición GET no termina la sesión
- **WHEN** se realiza una petición GET al endpoint de logout
- **THEN** el sistema SHALL NOT procesarla como un logout y la sesión de usuario SHALL
  permanecer válida