# Tasks: fix-post-login-redirect

## 1. Backend: destino post-login fijo

- [x] 1.1 `KeycloakSecurityConfig`: extraer la construcción del successHandler a un método de bean (`oauth2SuccessHandler()`) que devuelva `SimpleUrlAuthenticationSuccessHandler` con destino `/` (design D1) y cablearlo en el bloque `oauth2Login` de `filterChain`; dejar intactos `redirectionEndpoint` y `failureHandler`.
- [x] 1.2 Test focalizado del successHandler (design D4.1): con una petición guardada en la sesión (`HttpSessionRequestCache`), el redirect target es `/` y no la URL guardada.
- [x] 1.3 Test de integración MockMvc (design D4.2): petición API no autenticada → 401 (request queda guardada en la sesión); después `GET /` con `returnUrl` válida en sesión → redirect al frontend; sesión con saved-request presente → el destino sigue siendo `/` (no la URL guardada). Si el apoyo de test oauth2 ya existe en el repo, usarlo; si no, documentar la cobertura 1.2+1.3 como suficiente (design D4.3).

## 2. Documentación

- [x] 2.1 Revisar los javadoc de `ReturnUrlFilter` y `HomeController`: la premisa "Spring redirige siempre a la raíz del backend" pasa a ser literalmente cierta; ajustar el comentario si procede (ajuste menor, sin cambio de comportamiento).

## 3. Verificación

- [x] 3.1 `cd backend && mvn test` en verde (suite completa).
- [x] 3.2 Smoke manual con el stack levantado: caducar la sesión (borrar `JSESSIONID`), recargar la app, re-loginear con Keycloak SSO → el navegador aterriza en el frontend (no en `/api/v1/raids/stream` ni en otra petición guardada).