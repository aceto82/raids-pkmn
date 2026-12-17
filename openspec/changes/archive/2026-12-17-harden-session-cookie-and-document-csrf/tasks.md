# Tasks

## 1. Config de la cookie de sesión

- [x] 1.1 Añadir en `application.yml` bajo `server:` las propiedades `servlet.session.cookie.same-site: lax` y `servlet.session.cookie.http-only: true`, con un comentario que deje constar la premisa de despliegue same-site entre frontend y API (change harden-session-cookie-and-document-csrf). Verificación: `mvn -q test-compile` compila y la app arranca con la config (el contexto de los tests la carga sin error).
- [x] 1.2 Test de los atributos de la cookie contra Tomcat embebido: nuevo `SessionCookieAttributesTest` (paquete `security`, `webEnvironment = RANDOM_PORT` — MockMvc no emite `Set-Cookie`, limitación descubierta en la implementación; ver design D4), GET a `/oauth2/authorization/keycloak` sin seguir la redirección, asertar sobre el header `Set-Cookie` que la JSESSIONID se emite con `SameSite=Lax` y `HttpOnly`. Verificación: el test pasa en verde.

## 2. Documentación de la decisión CSRF

- [x] 2.1 Añadir javadoc en `KeycloakSecurityConfig` (paquete `security`) documentando: por qué `/api/**` excluye CSRF (SPA + cookie de sesión), las premisas que lo hacen aceptable (gating por content-type y preflight CORS en `POST /raids`, `HiddenHttpMethodFilter` deshabilitado → DELETE inalcanzable por formularios, superficie viva acotada a `POST /{id}/confirm` de impacto menor, cookie `SameSite=Lax`), y el disparador para revisitarlo (despliegue cross-site o escalada del modelo de amenaza → `SameSite=None` + tokens CSRF, o Bearer, pasan a requisito). Sin cambio de comportamiento. Verificación: `mvn -q test-compile` compila.

## 3. Verificación

- [x] 3.1 Ejecutar la suite completa del backend (`mvn test`): sin regresiones, con el test de atributos de cookie en verde. Verificación: suite completa en verde.

## Workflow follow-up

- Sincronizar el delta de `backend-api-security` con el spec principal (`openspec sync` o el flujo habitual del proyecto).
- Archivar el change cuando la revisión del proyecto lo dé por satisfecho.
- Verificar el resultado archivado (spec principal actualizado, change en `archive/`).
