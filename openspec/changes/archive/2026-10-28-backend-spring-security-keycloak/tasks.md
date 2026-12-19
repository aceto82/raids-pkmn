# Tasks

## 1. Dependencias y configuración

- [x] 1.1 Actualizar `backend/pom.xml`: añadir `org.springframework.security:spring-security-oauth2-client` y eliminar `org.keycloak:keycloak-spring-boot-starter`. Verificar: `mvn -q -DskipTests compile` tiene éxito en `backend/`.
- [x] 1.2 Actualizar `backend/src/main/resources/application.yml`: añadir `spring.security.oauth2.client.registration.keycloak` (client-id/client-secret desde `KEYCLOAK_CLIENT_ID`/`KEYCLOAK_CLIENT_SECRET`, `authorization-grant-type: authorization_code`, `client-authentication-method: client_secret_basic`, `redirect-uri: "{baseUrl}/oauth2/callback"`, `scope: openid`) y `spring.security.oauth2.client.provider.keycloak` (endpoints OIDC de Keycloak construidos desde `KEYCLOAK_AUTH_URL` y `KEYCLOAK_REALM`, incluyendo `logout-uri` y `user-name-attribute: preferred_username`); eliminar los bloques `spring.security.oauth2.resourceserver` y `keycloak.*`; añadir `app.security.allowed-origins` con default `http://localhost:4200`. Verificar: `mvn -q -DskipTests compile` tiene éxito y los nuevos tests de integración de seguridad del grupo 2 arrancan el contexto con estas propiedades.

## 2. Cadena de filtros de seguridad

- [x] 2.1 Reescribir `backend/src/main/java/com/raids/pkmn/KeycloakSecurityConfig`: habilitar `oauth2Login()` (paths por defecto `/oauth2/authorization/keycloak` y `/oauth2/callback`), exigir `anyRequest().authenticated()`, ignorar CSRF para `/api/**` y exponer un bean `CorsConfigurationSource` construido desde `app.security.allowed-origins` con `allowCredentials(true)`. Verificar: el nuevo test de integración `KeycloakSecurityConfigTest` pasa — el contexto de la aplicación carga y un `GET /api/v1/gyms` no autenticado devuelve HTTP 401.
- [x] 2.2 Añadir un test de login-redirect: `GET /oauth2/authorization/keycloak` responde con 302 y su `Location` contiene el path `/protocol/openid-connect/auth` del realm y el `client_id` configurado. Verificar: el test pasa usando propiedades de Keycloak con scope de test (no se requiere Keycloak corriendo).
- [x] 2.3 Añadir un test de CORS: una petición desde un origen de frontend permitido con la cabecera `Origin` recibe `Access-Control-Allow-Origin` y `Access-Control-Allow-Credentials: true`. Verificar: el test pasa.

## 3. Flujo de login y sesión (end-to-end)

- [x] 3.1 Añadir un test end-to-end usando el soporte de test de OAuth2 client de Spring Security (`@AutoConfigureOAuth2Client` y `@AutoConfigureMockOAuth2AuthorizationServer`): simular el redirect de authorize → callback con código de autorización → intercambio de token, y asertar que se establece una sesión de usuario y que una llamada subsiguiente a la API que lleva la sesión devuelve HTTP 200. Verificar: el test compila y pasa.
- [x] 3.2 Añadir un test de logout: tras el flujo de login, `GET /logout` invalida la sesión y una llamada subsiguiente a la API devuelve HTTP 401. Verificar: el test pasa.

## 4. Configuración de Keycloak y documentación

- [x] 4.1 En la consola de administración de Keycloak (realm `raid-pkm-realm`), asegurar que el client confidencial `raids-pkmn-backend` lista `http://localhost:8080/oauth2/callback` entre sus redirect URIs válidas. Verificar: ejecutar el backend con `deploy.sh backend`, abrir `http://localhost:8080/oauth2/authorization/keycloak` en un navegador, completar el login contra el Keycloak en ejecución y confirmar que `GET /api/v1/gyms` con la cookie de sesión devuelve 200 y que `GET /logout` termina la sesión.
- [x] 4.2 Documentar el flujo de autenticación en `README.md` (endpoint de login, callback, cookie de sesión, logout, variables de entorno requeridas y `app.security.allowed-origins`). Verificar: la sección del README existe y sus endpoints y variables de entorno coinciden con la configuración implementada.

## Seguimiento del workflow

- Archivar el change tras la revisión y cuando todas las tareas estén completas.
- Verificar el resultado archivado.