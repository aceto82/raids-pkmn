# Proposal

## Why

El backend actualmente solo tiene una configuración de seguridad stub (`KeycloakSecurityConfig` con un comentario placeholder) y una spec (`backend-api-security`) que describe la validación cruda de JWT bearer token de Keycloak, pero no existe un proceso real de autenticación: no hay flujo de login, ni intercambio de código, ni sesión de usuario. La aplicación necesita Spring Security en sí para gestionar el flujo completo de autorización de código de OAuth 2.0 contra Keycloak — redirect, intercambio de código y sesión — enteramente en el backend, de modo que el frontend Angular siga funcionando sin cambios contra la API REST.

## What Changes

- Reemplazar el `KeycloakSecurityConfig` stub con una configuración real de login OAuth 2.0 de Spring Security (`oauth2Login()`): el backend redirige el navegador a Keycloak, recibe el callback con el código de autorización, intercambia el código por tokens y establece una sesión de usuario autenticada.
- **BREAKING**: El modelo de autenticación pasa de aceptar JWT bearer tokens crudos de Keycloak (modo OAuth2 resource-server, actualmente configurado pero sin testear) a autenticación basada en sesión: las peticiones de API se autorizan mediante una sesión del lado del servidor (cookie de sesión HttpOnly). Las peticiones sin una sesión válida reciben HTTP 401.
- Añadir la dependencia `spring-security-oauth2-client` y eliminar el `keycloak-spring-boot-starter` legacy y las propiedades `spring.security.oauth2.resourceserver.jwt` / `keycloak.*`, que quedan reemplazadas por el registro del client.
- Configurar el registro del client OAuth 2.0 de Keycloak y el provider en `application.yml` usando las variables de entorno existentes (`KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET`), con el scope `openid`.
- Exponer los paths estándar de login OAuth 2.0: `/oauth2/authorization/keycloak` (inicia el redirect a Keycloak) y `/oauth2/callback` (recibe el código de autorización).
- Añadir soporte de logout con single sign-out de Keycloak.
- Permitir el origen del frontend con credenciales CORS de modo que la cookie de sesión funcione desde la app Angular.
- Añadir tests de integración que cubran el acceso no autenticado (401), el redirect de login y el establecimiento de la sesión.

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `backend-api-security`: El modelo de autenticación pasa de "exigir la validación de JWT en todos los endpoints de la API" a "todos los endpoints de la API requieren una sesión autenticada establecida mediante el flujo de autorización de código de OAuth 2.0 con Keycloak, gestionado por Spring Security (cookie de sesión)".

## Impact

- Código: `backend/src/main/java/com/raids/pkmn/KeycloakSecurityConfig.java` (reescrito), `backend/pom.xml` (cambio de dependencia), `backend/src/main/resources/application.yml` (la configuración de client/provider OAuth2 reemplaza la configuración JWT de resource-server).
- Tests: nuevos tests de integración bajo `backend/src/test/java` para el flujo de login y el comportamiento 401.
- Sin cambios en el frontend (la app Angular sigue llamando a la API REST; la sesión se lleva por cookie, CORS con credenciales configurado en el backend).
- Administración de Keycloak: el client confidencial existente `raids-pkmn-backend` en el realm `raid-pkm-realm` debe listar la URL de callback del backend (`http://localhost:8080/oauth2/callback`) entre sus redirect URIs válidas (prerrequisito operativo, sin cambio de código).