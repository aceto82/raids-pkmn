# Design

## Context

- Backend: Spring Boot 4.1.1 (Java 21) at `backend/`. `spring-boot-starter-security` is present, but `KeycloakSecurityConfig` is a stub (placeholder comment, no OAuth2 flow). `application.yml` currently configures OAuth2 **resource-server** JWT validation (`spring.security.oauth2.resourceserver.jwt.*`) plus legacy `keycloak.*` properties, and `pom.xml` depends on `keycloak-spring-boot-starter` 24.0.0 (a legacy, resource-server-oriented starter that predates Spring Security 7 and does not implement a login flow).
- Keycloak 26.8.0 runs via docker-compose on port 8181 (realm `raid-pkm-realm`, confidential client `raids-pkmn-backend`). Env vars already exist in `.env`: `KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`.
- Backend serves on port 8080; gym endpoints (`/api/v1/gyms/**`) are already annotated `@PreAuthorize("isAuthenticated()")`.
- Frontend (Angular 22, dev server port 4200) must not change: it will carry the backend session as a cookie.

## Goals / Non-Goals

**Goals:**
- Full OAuth 2.0 authorization code flow against Keycloak, managed end-to-end by Spring Security: redirect, code exchange, session establishment.
- Session-based (server-side, HttpOnly cookie) authorization of all API endpoints; HTTP 401 without a valid session.
- Logout with Keycloak single sign-out.
- CORS with credentials so the Angular frontend can use the session cookie cross-origin.
- Test coverage for unauthenticated access, the login redirect, and the code-exchange/session flow.

**Non-Goals:**
- No frontend changes.
- No role/claim-based access control (access stays `isAuthenticated()`).
- No stateless Bearer-token mode and no removal of the existing resource-server behavior *for other services* — if a future service needs token-based calls, that is a separate change.
- No persistence of user data or session data (project rule: no sensitive data stored; in-memory session only).
- No changes to the Keycloak docker-compose deployment itself.

## Decisions

### 1. Use Spring Security's native OAuth 2.0 login (`spring-security-oauth2-client`), drop `keycloak-spring-boot-starter`
Spring Security 7 implements the authorization code flow out of the box: `OAuth2AuthorizationRequestRedirectFilter` starts the flow at `/oauth2/authorization/{registrationId}` and `OAuth2LoginAuthenticationFilter` handles the callback, exchanges the code for tokens, and stores the principal in the `SecurityContext` (session). The legacy `keycloak-spring-boot-starter` (24.0.0) targets resource-server JWT validation, does not implement login/session, and is from a Spring Security 6-era API surface.
- **Alternative considered:** keep the starter and build the login flow manually. **Rejected:** duplicates token handling and fights the framework.
- Dependency change: add `org.springframework.security:spring-security-oauth2-client`; remove `org.keycloak:keycloak-spring-boot-starter`.

### 2. Session-based security with HttpOnly cookie (not stateless Bearer)
Chosen by the user: Spring Security manages "la sesión del usuario". The default servlet session works: after a successful code exchange the `OAuth2AuthenticationToken` principal is saved in the session, and subsequent API calls are authorized by the session cookie. The frontend needs zero changes.
- **Alternative considered:** return the token to the SPA and have it send a Bearer token. **Rejected:** requires frontend changes (out of scope) and loses the "session managed by the backend" requirement.
- Session settings: keep Spring defaults — `SessionCreationPolicy.IF_REQUIRED` and the default session-fixation protection (new session on authentication). No custom session store (single backend instance in docker-compose; see Risks).

### 3. Standard login endpoints
Use Spring Security's default OAuth2 login paths with registration id `keycloak`:
- `GET /oauth2/authorization/keycloak` → 302 to the Keycloak authorization endpoint.
- `GET /oauth2/callback` → receives `code` and `state`, performs the code exchange, establishes the session, redirects back to the application root.
- `GET|POST /logout` → invalidates the session and performs Keycloak single sign-out.
- **Alternative considered:** custom `OAuth2AuthorizationRequestResolver` paths. **Rejected:** no benefit; default paths are documented and predictable.

### 4. Configuration via `spring.security.oauth2.client` properties (env-var driven)
In `application.yml`, replace the resource-server JWT block and the `keycloak.*` block with:

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          keycloak:
            client-id: ${KEYCLOAK_CLIENT_ID}
            client-secret: ${KEYCLOAK_CLIENT_SECRET}
            client-name: Keycloak
            client-authentication-method: client_secret_basic
            authorization-grant-type: authorization_code
            redirect-uri: "{baseUrl}/oauth2/callback"
            scope: openid
        provider:
          keycloak:
            authorization-uri: ${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/auth
            token-uri: ${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/token
            user-info-uri: ${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/userinfo
            jwk-set-uri: ${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/certs
            logout-uri: ${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/logout
            user-name-attribute: preferred_username
```

`{baseUrl}` template variable resolves from the request (correct behind a proxy). The confidential client uses `client_secret_basic` (default). Scope is `openid` (minimum needed for an authenticated principal); additional scopes can be added later via the property without code changes.

### 5. Security filter chain
Rewrite `KeycloakSecurityConfig`:
- `http.oauth2Login(withDefaults())` — registers the redirect + login filters and logout.
- `http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())` — all endpoints (including `/api/v1/**`) require the session.
- CSRF: `ignoringRequestMatchers("/api/**")` — the API is read-only today and is consumed via XHR from the SPA; a header-based CSRF token is impractical there. All other paths keep CSRF.
- CORS: a `CorsConfigurationSource` bean allowing the frontend origin(s) from a new property `app.security.allowed-origins` (default `http://localhost:4200`), with `allowCredentials(true)`, all methods/headers for the API. This is what makes the session cookie usable cross-origin from the dev server.

### 6. Testing strategy
- Integration test (MockMvc + Spring Security): `GET /api/v1/gyms` without a session → 401.
- Integration test: `GET /oauth2/authorization/keycloak` → 302 with `Location` containing the Keycloak authorization endpoint and `client_id` (no Keycloak running needed).
- End-to-end test using `@AutoConfigureMockOAuth2AuthorizationServer` (spring-security-oauth2-client test support): simulate the authorize → code callback → token exchange; assert a session is established and an API call with that session returns 200.
- Logout test: after login, `GET /logout` → session invalidated (subsequent API call → 401).

## Risks / Trade-offs

- **Keycloak client must allow the redirect URI** (`http://localhost:8080/oauth2/callback`) → Mitigation: explicit operational prerequisite task (verify in the Keycloak admin console); a code-exchange failure then surfaces as a clear 401/error on the callback, and the e2e test documents the expected flow.
- **CSRF disabled for `/api/**`** is safe while the API is read-only → Mitigation: document in the README; revisit if state-changing endpoints are added (header-token CSRF or re-enable with an SPA token).
- **In-memory sessions limit horizontal scaling** (sticky sessions or external session store needed) → Mitigation: acceptable for the current single-backend-instance docker-compose deployment; recorded as a trade-off.
- **CORS + credentials couples deployment origins** → Mitigation: allowed origins are a property (`app.security.allowed-origins`), so production domains only require a config change.
- **Removing the resource-server JWT config breaks token-based clients** (none exist today; the frontend is not yet calling the API) → Mitigation: flagged as a non-goal; a future token-based integration is a separate change.

## Migration Plan

1. Apply dependency, configuration, and security-filter changes in `backend/`; run the backend test suite.
2. Operational prerequisite: in the Keycloak admin console, ensure client `raids-pkmn-backend` in realm `raid-pkm-realm` lists `http://localhost:8080/oauth2/callback` among its valid redirect URIs.
3. Deploy with `deploy.sh backend`; manually verify: open `http://localhost:8080/oauth2/authorization/keycloak`, log in via Keycloak, then call `/api/v1/gyms` with the session cookie (200) and `/logout`.
4. Rollback: revert the backend changes; the previous stub behavior (everything 401, no working login) is restored — no data migration involved.

## Open Questions

- Additional OIDC scopes (`profile`, `email`) beyond `openid`: deferred; adding scopes is a property change, no spec impact.
- A "current user" endpoint (e.g. `/api/v1/me`): out of scope; can be added later without changing this spec.
- Production CORS origins: answered by the `app.security.allowed-origins` property; no spec impact.
