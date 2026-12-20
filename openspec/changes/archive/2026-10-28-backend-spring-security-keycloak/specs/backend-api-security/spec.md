# Spec Delta

## MODIFIED Requirements

### Requirement: Integración con Keycloak
El sistema SHALL integrar Keycloak como proveedor de autenticación mediante el flujo de autorización de OAuth 2.0 gestionado por Spring Security: el backend redirige al user-agent a Keycloak para autenticarse, intercambia el código de autorización por tokens en el callback y autoriza las peticiones de API mediante la sesión de usuario resultante.

#### Scenario: Redirección de login
- **WHEN** un user-agent no autenticado solicita el endpoint de login OAuth 2.0 del backend
- **THEN** el sistema SHALL redirigir al user-agent al endpoint de autorización de Keycloak para el realm y el client configurados

#### Scenario: Autenticación correcta
- **WHEN** Keycloak redirige al user-agent de vuelta al callback del backend con un código de autorización válido
- **THEN** el sistema SHALL intercambiar el código por tokens y establecer una sesión de usuario autenticada para el user-agent

#### Scenario: Petición de API autenticada
- **WHEN** un user-agent con una sesión de usuario válida realiza una petición de API
- **THEN** el sistema SHALL aceptar la petición y procesarla

#### Scenario: Token inválido o ausente
- **WHEN** el callback llega con un código de autorización inválido o ausente
- **THEN** el sistema SHALL rechazar el login y responder con HTTP 401 Unauthorized

#### Scenario: Petición de API no autenticada
- **WHEN** una petición de API no incluye una sesión de usuario válida
- **THEN** el sistema SHALL responder con HTTP 401 Unauthorized

## ADDED Requirements

### Requirement: Terminación de la sesión de usuario
El sistema SHALL terminar la sesión de usuario autenticada al hacer logout y coordinar el single sign-out con Keycloak.

#### Scenario: Logout
- **WHEN** un usuario autenticado solicita el endpoint de logout
- **THEN** el sistema SHALL invalidar la sesión y redirigir al user-agent al endpoint de logout de Keycloak

### Requirement: Soporte de sesión cross-origin
El sistema SHALL permitir peticiones cross-origin desde los orígenes del frontend configurados y permitir que la cookie de sesión de usuario sea llevada por esas peticiones.

#### Scenario: Petición cross-origin con sesión
- **WHEN** una petición se origina en un origen de frontend permitido y lleva la cookie de sesión de usuario
- **THEN** el sistema SHALL procesar la petición y devolver cabeceras CORS que permiten al frontend usar la sesión