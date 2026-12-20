# Proposal: fix-post-login-redirect

## Why

Tras caducar la sesión y re-autenticarse (hallazgo detectado en el smoke manual del change `harden-frontend-open-findings`), el navegador puede aterrizar en el endpoint del stream SSE (`/api/v1/raids/stream`, renderizando los heartbeats `:hb` como documento) en vez de volver al frontend. Causa raíz: el `RequestCache` default de Spring Security guarda la primera petición denegada —casi siempre la conexión EventSource que la app abre al arrancar— y el successHandler default de `oauth2Login` (`SavedRequestAwareAuthenticationSuccessHandler`) redirige a esa petición guardada, cortocircuitando el mecanismo previsto (`HomeController` + `returnUrl` de sesión) que `ReturnUrlFilter` y `HomeController` documentan como el flujo de redirección post-login. El diseño asumía que "Spring redirige siempre a la raíz del backend"; el `RequestCache` default rompe esa premisa.

## What Changes

- **Backend (`KeycloakSecurityConfig`)**: el login OAuth 2.0 SHALL redirigir siempre a la raíz del backend tras autenticar, ignorando cualquier petición guardada en el `RequestCache` (successHandler que fija `/` como destino), de modo que `HomeController` resuelva el `returnUrl` de sesión (o el origen del frontend por defecto). No hay páginas backend que dependan del redirección a petición guardada (la app es frontend-driven), así que se pierde comportamiento indeseado, no funcional.
- **Sin cambios en el frontend**: el interceptor 401 y la sonda del stream SSE (change `harden-frontend-open-findings`) siguen igual; el fix es exclusivamente de dónde aterriza el user-agent tras el login.
- **Sin BREAKING**: la API REST, los códigos de estado y el flujo oauth2 (authorization code + callback) no cambian; solo el destino de la redirección post-login.

## Capabilities

### Modified Capabilities
- `backend-api-security`: requisito nuevo — *Redirección post-login al frontend*: tras autenticar vía Keycloak, el user-agent SHALL llegar a la URL del frontend (`returnUrl` validado en sesión u origen por defecto) y NO a una petición de API guardada en el `RequestCache`.

### New Capabilities

(ninguna)

### Removed Capabilities

(ninguna)

## Impact

- **Código afectado**: `backend/src/main/java/com/raids/pkmn/security/KeycloakSecurityConfig.java` (successHandler de `oauth2Login`) y su test de configuración de seguridad; comentario de `ReturnUrlFilter`/`HomeController` que pasa a ser literalmente cierto (ajuste de javadoc si procede).
- **Tests**: test de integración (MockMvc) que reproduzca la cadena: petición API no autenticada (queda guardada) → éxito oauth2 → la redirección va a `/` y no a la URL guardada.
- **Sin cambios** en la API REST, en los contratos JSON, en el frontend ni en los datos.
- **Riesgo bajo**: el change solo afecta al destino de la redirección post-login; el resto del flujo oauth2 (intercambio de código, sesión, 401) queda intacto.