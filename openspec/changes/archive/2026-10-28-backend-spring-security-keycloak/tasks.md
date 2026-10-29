# Tasks

## 1. Dependencies and configuration

- [x] 1.1 Update `backend/pom.xml`: add `org.springframework.security:spring-security-oauth2-client` and remove `org.keycloak:keycloak-spring-boot-starter`. Verify: `mvn -q -DskipTests compile` succeeds in `backend/`.
- [x] 1.2 Update `backend/src/main/resources/application.yml`: add `spring.security.oauth2.client.registration.keycloak` (client-id/client-secret from `KEYCLOAK_CLIENT_ID`/`KEYCLOAK_CLIENT_SECRET`, `authorization-grant-type: authorization_code`, `client-authentication-method: client_secret_basic`, `redirect-uri: "{baseUrl}/oauth2/callback"`, `scope: openid`) and `spring.security.oauth2.client.provider.keycloak` (Keycloak OIDC endpoints built from `KEYCLOAK_AUTH_URL` and `KEYCLOAK_REALM`, including `logout-uri` and `user-name-attribute: preferred_username`); remove the `spring.security.oauth2.resourceserver` and `keycloak.*` blocks; add `app.security.allowed-origins` with default `http://localhost:4200`. Verify: `mvn -q -DskipTests compile` succeeds and the new security integration tests in group 2 start the context with these properties.

## 2. Security filter chain

- [x] 2.1 Rewrite `backend/src/main/java/com/raids/pkmn/KeycloakSecurityConfig`: enable `oauth2Login()` (default paths `/oauth2/authorization/keycloak` and `/oauth2/callback`), enforce `anyRequest().authenticated()`, ignore CSRF for `/api/**`, and expose a `CorsConfigurationSource` bean built from `app.security.allowed-origins` with `allowCredentials(true)`. Verify: new integration test `KeycloakSecurityConfigTest` passes — the application context loads and an unauthenticated `GET /api/v1/gyms` returns HTTP 401.
- [x] 2.2 Add a login-redirect test: `GET /oauth2/authorization/keycloak` responds with 302 and its `Location` contains the realm's `/protocol/openid-connect/auth` path and the configured `client_id`. Verify: the test passes using test-scoped Keycloak properties (no running Keycloak required).
- [x] 2.3 Add a CORS test: a request from an allowed frontend origin with the `Origin` header receives `Access-Control-Allow-Origin` and `Access-Control-Allow-Credentials: true`. Verify: the test passes.

## 3. Login flow and session (end-to-end)

- [x] 3.1 Add an end-to-end test using Spring Security's OAuth2 client test support (`@AutoConfigureOAuth2Client` and `@AutoConfigureMockOAuth2AuthorizationServer`): simulate the authorize redirect → callback with authorization code → token exchange, and assert that a user session is established and a subsequent API call carrying the session returns HTTP 200. Verify: the test compiles and passes.
- [x] 3.2 Add a logout test: after the login flow, `GET /logout` invalidates the session and a subsequent API call returns HTTP 401. Verify: the test passes.

## 4. Keycloak setup and documentation

- [x] 4.1 In the Keycloak admin console (realm `raid-pkm-realm`), ensure the confidential client `raids-pkmn-backend` lists `http://localhost:8080/oauth2/callback` among its valid redirect URIs. Verify: run the backend with `deploy.sh backend`, open `http://localhost:8080/oauth2/authorization/keycloak` in a browser, complete login against the running Keycloak, and confirm `GET /api/v1/gyms` with the session cookie returns 200 and `GET /logout` ends the session.
- [x] 4.2 Document the authentication flow in `README.md` (login endpoint, callback, session cookie, logout, required environment variables, and `app.security.allowed-origins`). Verify: the README section exists and its endpoints and environment variables match the implemented configuration.

## Workflow follow-up

- Archive the change after review and all tasks are complete.
- Verify the archived result.
