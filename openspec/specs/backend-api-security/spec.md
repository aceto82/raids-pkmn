# backend-api-security Specification

## Purpose
Provide authentication and role-based access control for all backend API endpoints using Keycloak.

## Requirements

### Requirement: Keycloak integration
The system SHALL integrate Keycloak as the authentication provider through the OAuth 2.0 authorization code flow managed by Spring Security: the backend redirects the user-agent to Keycloak to authenticate, exchanges the authorization code for tokens on the callback, and authorizes API requests by the resulting user session.

#### Scenario: Login redirect
- **WHEN** an unauthenticated user-agent requests the OAuth 2.0 login endpoint of the backend
- **THEN** the system SHALL redirect the user-agent to the Keycloak authorization endpoint for the configured realm and client

#### Scenario: Successful authentication
- **WHEN** Keycloak redirects the user-agent back to the backend callback with a valid authorization code
- **THEN** the system SHALL exchange the code for tokens and establish an authenticated user session for the user-agent

#### Scenario: Authenticated API request
- **WHEN** an API request is made by a user-agent holding a valid user session
- **THEN** the system SHALL accept the request and process it

#### Scenario: Invalid or missing token
- **WHEN** the callback arrives with an invalid or missing authorization code
- **THEN** the system SHALL reject the login and respond with HTTP 401 Unauthorized

#### Scenario: Unauthenticated API request
- **WHEN** an API request does not include a valid user session
- **THEN** the system SHALL respond with HTTP 401 Unauthorized

### Requirement: User session termination
The system SHALL terminate the authenticated user session on logout and coordinate
single sign-out with Keycloak. The logout endpoint SHALL accept POST requests only;
GET requests to the logout endpoint SHALL NOT be processed as a logout and SHALL NOT
invalidate the session, so that a session cannot be terminated by a passive or
accidental GET navigation (for example an embedded resource or a crafted link).

#### Scenario: Logout
- **WHEN** an authenticated user sends a POST request to the logout endpoint
- **THEN** the system SHALL invalidate the session and redirect the user-agent to the
  Keycloak logout endpoint, coordinating single sign-out

#### Scenario: GET request does not terminate the session
- **WHEN** a GET request is made to the logout endpoint
- **THEN** the system SHALL NOT process it as a logout and the user session SHALL
  remain valid

### Requirement: Cross-origin session support
The system SHALL allow cross-origin requests from the configured frontend origins and permit the user session cookie to be carried by those requests.

#### Scenario: Cross-origin request with session
- **WHEN** a request originates from an allowed frontend origin and carries the user session cookie
- **THEN** the system SHALL process the request and return CORS headers that let the frontend use the session

### Requirement: Cookie de sesión con atributos endurecidos
El sistema SHALL emitir la cookie de sesión del usuario autenticado (JSESSIONID) con los
atributos `SameSite=Lax` y `HttpOnly` explícitos, configurados en la aplicación y no
delegados al default del navegador. El sistema SHALL operar bajo la premisa de despliegue
same-site entre frontend y API: los requests cross-origin pero same-site (distinto puerto
u host del mismo registrable domain) de los orígenes permitidos continúan llevando la
cookie de sesión, y los requests cross-site no la llevan.

#### Scenario: Atributos de la cookie de sesión
- **WHEN** el sistema establece la sesión de un usuario autenticado
- **THEN** la cookie JSESSIONID se emite con los atributos `SameSite=Lax` y `HttpOnly`

#### Scenario: Sesión transportada en requests cross-origin same-site
- **WHEN** el frontend, desde un origen permitido y same-site con la API, realiza una
  petición con credenciales hacia un endpoint de la API
- **THEN** la petición lleva la cookie de sesión y se procesa con la sesión del usuario
