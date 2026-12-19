# Design

## Context

- Backend: Spring Boot 4.1.1 (Java 21) en `backend/`. `spring-boot-starter-security` está presente, pero `KeycloakSecurityConfig` es un stub (comentario placeholder, sin flujo OAuth2). `application.yml` actualmente configura la validación JWT OAuth2 **resource-server** (`spring.security.oauth2.resourceserver.jwt.*`) además de las propiedades legacy `keycloak.*`, y `pom.xml` depende de `keycloak-spring-boot-starter` 24.0.0 (un starter legacy orientado a resource-server que precede a Spring Security 7 y no implementa un flujo de login).
- Keycloak 26.8.0 corre vía docker-compose en el puerto 8181 (realm `raid-pkm-realm`, client confidencial `raids-pkmn-backend`). Las variables de entorno ya existen en `.env`: `KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`.
- El backend sirve en el puerto 8080; los endpoints de gym (`/api/v1/gyms/**`) ya están anotados con `@PreAuthorize("isAuthenticated()")`.
- El frontend (Angular 22, dev server puerto 4200) no debe cambiar: llevará la sesión del backend como una cookie.

## Goals / Non-Goals

**Goals:**
- Flujo completo de autorización de código OAuth 2.0 contra Keycloak, gestionado end-to-end por Spring Security: redirect, intercambio de código, establecimiento de la sesión.
- Autorización basada en sesión (del lado del servidor, cookie HttpOnly) de todos los endpoints de la API; HTTP 401 sin una sesión válida.
- Logout con single sign-out de Keycloak.
- CORS con credenciales de modo que el frontend Angular pueda usar la cookie de sesión cross-origin.
- Cobertura de tests para el acceso no autenticado, el redirect de login y el flujo de intercambio de código/sesión.

**Non-Goals:**
- Sin cambios en el frontend.
- Sin control de acceso basado en roles/claims (el acceso sigue siendo `isAuthenticated()`).
- Sin modo stateless de Bearer token y sin eliminar el comportamiento resource-server existente *para otros servicios* — si un servicio futuro necesita llamadas basadas en token, eso es un change separado.
- Sin persistencia de datos de usuario o de sesión (regla del proyecto: no se almacenan datos sensibles; solo sesión en memoria).
- Sin cambios en el despliegue docker-compose de Keycloak en sí.

## Decisions

### 1. Usar el login OAuth 2.0 nativo de Spring Security (`spring-security-oauth2-client`), descartar `keycloak-spring-boot-starter`
Spring Security 7 implementa el flujo de autorización de código out of the box: `OAuth2AuthorizationRequestRedirectFilter` inicia el flujo en `/oauth2/authorization/{registrationId}` y `OAuth2LoginAuthenticationFilter` gestiona el callback, intercambia el código por tokens y almacena el principal en el `SecurityContext` (sesión). El `keycloak-spring-boot-starter` legacy (24.0.0) apunta a la validación JWT de resource-server, no implementa login/sesión y es de una superficie de API de la era de Spring Security 6.
- **Alternativa considerada:** mantener el starter y construir el flujo de login manualmente. **Rechazada:** duplica el manejo de tokens y combate con el framework.
- Cambio de dependencia: añadir `org.springframework.security:spring-security-oauth2-client`; eliminar `org.keycloak:keycloak-spring-boot-starter`.

### 2. Seguridad basada en sesión con cookie HttpOnly (no Bearer stateless)
Elegido por el usuario: Spring Security gestiona "la sesión del usuario". La sesión servlet por defecto funciona: tras un intercambio de código exitoso, el principal `OAuth2AuthenticationToken` se guarda en la sesión, y las llamadas subsiguientes a la API se autorizan por la cookie de sesión. El frontend no necesita ningún cambio.
- **Alternativa considerada:** devolver el token a la SPA y que esta envíe un Bearer token. **Rechazada:** requiere cambios en el frontend (fuera de alcance) y pierde el requisito de "sesión gestionada por el backend".
- Configuración de sesión: mantener los defaults de Spring — `SessionCreationPolicy.IF_REQUIRED` y la protección por defecto contra session-fixation (nueva sesión al autenticar). Sin session store personalizado (instancia única del backend en docker-compose; ver Riesgos).

### 3. Endpoints de login estándar
Usar los paths de login OAuth2 por defecto de Spring Security con registration id `keycloak`:
- `GET /oauth2/authorization/keycloak` → 302 al endpoint de autorización de Keycloak.
- `GET /oauth2/callback` → recibe `code` y `state`, realiza el intercambio de código, establece la sesión y redirige de vuelta a la raíz de la aplicación.
- `GET|POST /logout` → invalida la sesión y realiza el single sign-out de Keycloak.
- **Alternativa considerada:** paths personalizados con `OAuth2AuthorizationRequestResolver`. **Rechazada:** sin beneficio; los paths por defecto están documentados son predecibles.

### 4. Configuración vía las propiedades `spring.security.oauth2.client` (guiada por variables de entorno)
En `application.yml`, reemplazar el bloque JWT de resource-server y el bloque `keycloak.*` con:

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

La variable de plantilla `{baseUrl}` se resuelve desde la request (correcto detrás de un proxy). El client confidencial usa `client_secret_basic` (default). El scope es `openid` (el mínimo necesario para un principal autenticado); se pueden añadir scopes adicionales más tarde vía la propiedad sin cambios de código.

### 5. Cadena de filtros de seguridad
Reescribir `KeycloakSecurityConfig`:
- `http.oauth2Login(withDefaults())` — registra los filtros de redirect + login y el logout.
- `http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())` — todos los endpoints (incluido `/api/v1/**`) requieren la sesión.
- CSRF: `ignoringRequestMatchers("/api/**")` — la API es hoy de solo lectura y se consume vía XHR desde la SPA; un token CSRF basado en header no es práctico allí. Todos los demás paths mantienen CSRF.
- CORS: un bean `CorsConfigurationSource` que permite el (los) origen(es) del frontend desde una nueva propiedad `app.security.allowed-origins` (default `http://localhost:4200`), con `allowCredentials(true)`, todos los métodos/headers para la API. Esto es lo que hace que la cookie de sesión sea utilizable cross-origin desde el dev server.

### 6. Estrategia de tests
- Test de integración (MockMvc + Spring Security): `GET /api/v1/gyms` sin sesión → 401.
- Test de integración: `GET /oauth2/authorization/keycloak` → 302 con `Location` conteniendo el endpoint de autorización de Keycloak y `client_id` (no se necesita Keycloak corriendo).
- Test end-to-end usando `@AutoConfigureMockOAuth2AuthorizationServer` (soporte de test de spring-security-oauth2-client): simular el authorize → callback con code → intercambio de token; asertar que se establece una sesión y que una llamada a la API con esa sesión devuelve 200.
- Test de logout: tras el login, `GET /logout` → sesión invalidada (llamada subsiguiente a la API → 401).

## Risks / Trade-offs

- **El client de Keycloak debe permitir el redirect URI** (`http://localhost:8080/oauth2/callback`) → Mitigación: tarea explícita de prerrequisito operativo (verificar en la consola de administración de Keycloak); un fallo en el intercambio de código se manifiesta entonces como un 401/error claro en el callback, y el test e2e documenta el flujo esperado.
- **CSRF deshabilitado para `/api/**`** es seguro mientras la API sea de solo lectura → Mitigación: documentar en el README; reconsiderar si se añaden endpoints que cambian estado (CSRF con token en header o re-habilitar con un token de la SPA).
- **Las sesiones en memoria limitan el escalado horizontal** (se necesitan sticky sessions o un session store externo) → Mitigación: aceptable para el despliegue docker-compose actual de instancia única del backend; registrado como trade-off.
- **CORS + credenciales acopla los orígenes de despliegue** → Mitigación: los orígenes permitidos son una propiedad (`app.security.allowed-origins`), de modo que los dominios de producción solo requieren un cambio de config.
- **Eliminar la configuración JWT de resource-server rompe los clients basados en token** (hoy no existen; el frontend aún no llama a la API) → Mitigación: marcado como non-goal; una integración futura basada en token es un change separado.

## Migration Plan

1. Aplicar los cambios de dependencia, configuración y cadena de filtros de seguridad en `backend/`; ejecutar la suite de tests del backend.
2. Prerrequisito operativo: en la consola de administración de Keycloak, asegurar que el client `raids-pkmn-backend` en el realm `raid-pkm-realm` lista `http://localhost:8080/oauth2/callback` entre sus redirect URIs válidas.
3. Desplegar con `deploy.sh backend`; verificar manualmente: abrir `http://localhost:8080/oauth2/authorization/keycloak`, loguearse vía Keycloak, luego llamar a `/api/v1/gyms` con la cookie de sesión (200) y `/logout`.
4. Rollback: revertir los cambios del backend; se restaura el comportamiento stub anterior (todo 401, sin login funcional) — no involucra migración de datos.

## Open Questions

- Scopes OIDC adicionales (`profile`, `email`) más allá de `openid`: aplazado; añadir scopes es un cambio de propiedad, sin impacto en la spec.
- Un endpoint de "usuario actual" (p. ej. `/api/v1/me`): fuera de alcance; puede añadirse más tarde sin cambiar esta spec.
- Orígenes CORS de producción: respondido por la propiedad `app.security.allowed-origins`; sin impacto en la spec.