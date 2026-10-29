# Proposal

## Why

The backend currently has only a stub security configuration (`KeycloakSecurityConfig` with a placeholder comment) and a spec (`backend-api-security`) that describes raw Keycloak JWT bearer-token validation, but no real authentication process exists: there is no login flow, no code exchange, and no user session. The application needs Spring Security itself to manage the full OAuth 2.0 authorization code flow against Keycloak — redirect, code exchange, and session — entirely in the backend, so the Angular frontend keeps working unchanged against the REST API.

## What Changes

- Replace the stub `KeycloakSecurityConfig` with a real Spring Security OAuth 2.0 login configuration (`oauth2Login()`): the backend redirects the browser to Keycloak, receives the callback with the authorization code, exchanges the code for tokens, and establishes an authenticated user session.
- **BREAKING**: The authentication model changes from accepting raw Keycloak bearer tokens (OAuth2 resource-server mode, currently configured but untested) to session-based authentication: API requests are authorized by a server-side session (HttpOnly session cookie). Requests without a valid session receive HTTP 401.
- Add the `spring-security-oauth2-client` dependency and remove the legacy `keycloak-spring-boot-starter` and the `spring.security.oauth2.resourceserver.jwt` / `keycloak.*` properties, which are superseded by the client registration.
- Configure the Keycloak OAuth 2.0 client registration and provider in `application.yml` using the existing environment variables (`KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`), with the `openid` scope.
- Expose the standard OAuth 2.0 login paths: `/oauth2/authorization/keycloak` (initiates the redirect to Keycloak) and `/oauth2/callback` (receives the authorization code).
- Add logout support with Keycloak single sign-out.
- Allow the frontend origin with CORS credentials so the session cookie works from the Angular app.
- Add integration tests covering unauthenticated access (401), the login redirect, and session establishment.

## Capabilities

### New Capabilities

- None.

### Modified Capabilities

- `backend-api-security`: The authentication model changes from "enforce JWT validation on all API endpoints" to "all API endpoints require an authenticated session established through the OAuth 2.0 authorization code flow with Keycloak, managed by Spring Security (session cookie)".

## Impact

- Code: `backend/src/main/java/com/raids/pkmn/KeycloakSecurityConfig.java` (rewritten), `backend/pom.xml` (dependency change), `backend/src/main/resources/application.yml` (OAuth2 client/provider configuration replaces resource-server JWT configuration).
- Tests: new integration tests under `backend/src/test/java` for the login flow and 401 behavior.
- No frontend changes (Angular app continues calling the REST API; session is carried by cookie, CORS with credentials configured on the backend).
- Keycloak administration: the existing confidential client `raids-pkmn-backend` in realm `raid-pkm-realm` must list the backend callback URL (`http://localhost:8080/oauth2/callback`) among its valid redirect URIs (operational prerequisite, no code change).
