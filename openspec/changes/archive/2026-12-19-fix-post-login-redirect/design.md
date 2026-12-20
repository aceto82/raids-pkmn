# Design: fix-post-login-redirect

## Contexto

Tras caducar la sesión, la primera petición denegada (casi siempre la conexión EventSource al stream SSE que la app abre al arrancar) queda guardada por el `RequestCache` default de Spring Security (`HttpSessionRequestCache`: `ExceptionTranslationFilter.sendStartAuthentication` guarda la petición **antes** de delegar en el entry point, incluso cuando el entry point responde 401 para `/api/**`). El successHandler default de `oauth2Login` (`SavedRequestAwareAuthenticationSuccessHandler`) prioriza esa petición guardada y redirige a ella, cortocircuitando el mecanismo previsto: `ReturnUrlFilter` guarda `returnUrl` en la sesión y `HomeController` (`GET /`) la resuelve tras el login. El javadoc de ambas clases asume que "Spring redirige siempre a la raíz del backend" — premisa que el `RequestCache` default rompe.

Hallazgo detectado en el smoke manual del change `harden-frontend-open-findings` (2026-12-19): tras borrar `JSESSIONID` y re-loginear con SSO de Keycloak, el navegador aterriza en `http://localhost:8080/api/v1/raids/stream` renderizando los heartbeats `:hb` como documento.

## Decisiones

### D1 — SuccessHandler que fija el destino a la raíz del backend

En `KeycloakSecurityConfig.filterChain`, el bloque `oauth2Login` recibe un successHandler explícito con destino `/`:

```java
.oauth2Login(oauth2 -> oauth2
        .redirectionEndpoint(redirection -> redirection.baseUri(CALLBACK_PATH))
        .successHandler(new SimpleUrlAuthenticationSuccessHandler("/"))
        .failureHandler(...))  // intacto
```

Tras autenticar, el user-agent siempre aterriza en `GET /` → `HomeController` → `returnUrl` de sesión (o origen por defecto). El `RequestCache` sigue guardando peticiones (comportamiento default), pero nunca se usan para redirigir: son inocuas y expiran con la sesión.

**Alternativas consideradas**:
- *(a)* `SavedRequestAwareAuthenticationSuccessHandler` + `setAlwaysUseDefaultTargetUrl(true)` + `setDefaultTargetUrl("/")`: rechazada — mismo resultado que la opción elegida con una indirección extra y estado mutable que no aporta nada.
- *(b)* Deshabilitar el `RequestCache` por completo: rechazada — `HttpSecurity` no expone un DSL público para sustituir/deshabilitar el cache de forma limpia en Spring Security 6/7; tocar `ExceptionTranslationFilter` a mano es más invasivo que un successHandler. Además, el guardado residual es inocuo.
- *(c)* `RequestCache` custom que excluya `/api/**`: rechazada — mismo resultado que D1 con más piezas móviles (matcher + wiring).

### D2 — `/` → `HomeController` es el destino correcto (mecanismo ya diseñado)

La app es frontend-driven: no hay páginas backend más allá de `/` (`HomeController`) y `/api/**`. Nada depende del redirección a petición guardada (ninguna deep-link del backend). Fijar `/` como destino único:

- Restaura el comportamiento que el javadoc de `ReturnUrlFilter`/`HomeController` ya documenta (la premisa "Spring siempre redirige a la raíz" pasa a ser literalmente cierta).
- Cubre **todas** las variantes de la petición guardada (stream, listado, cualquier endpoint `/api/**`), no solo el stream.
- Mantiene la validación de `returnUrl` contra `allowedOrigins` (anti open-redirect) en `ReturnUrlFilter`, intacta.

### D3 — Sin cambios en el frontend

La conexión eager del stream SSE (decisión D3 del change `harden-frontend-open-findings`) se mantiene: con este fix, que la request del stream sea la guardada es irrelevante — nunca se redirige a ella. El interceptor 401 y la sonda de sesión siguen igual.

### D4 — Estrategia de tests

1. **Test focalizado del successHandler**: extraer la construcción del handler a un método de bean (`oauth2SuccessHandler()`) para poder probarlo directamente: con una petición guardada en la sesión, el redirect target es `/` y no la URL guardada.
2. **Test de integración (MockMvc)**: petición API no autenticada → 401 (y request guardada en la sesión); después, `GET /` con `returnUrl` válida en sesión → redirect al frontend (comportamiento de `HomeController`, verificar que ya está cubierto y añadir el caso de la sesión con saved-request presente).
3. Simular el callback oauth2 completo (intercambio de código con Keycloak real o stub de `OAuth2AuthorizedClientService`) se considera **overkill**: el punto del fix es el destino de la redirección, cubierto por (1) y (2). Si la implementación encuentra un apoyo de test ya existente para el flujo oauth2, se usa; si no, se documenta la cobertura de (1)+(2) como suficiente.

### D5 — Nota de idioma en el sync

El delta de specs se escribe en español (regla de `openspec/config.yaml`), pero la main spec `backend-api-security` está en inglés. Al sincronizar, el requisito nuevo entrará en español dentro de una spec inglesa. Decisión: seguir la regla del config (artifacts en español); la traducción del requisito a inglés, si se desea, es una decisión separada del usuario (no bloquea el archive).

## Riesgos

| Riesgo | Mitigación |
|---|---|
| El successHandler rompa el flujo oauth2 existente (callback, failure handler) | El failure handler y el redirection endpoint quedan intactos; tests (1)+(2) verifican el destino |
| Algún flujo dependa del redirección a saved-request | Auditado: la app es frontend-driven, no hay páginas backend con deep-links; `HomeController` es el único destino previsto |
| `returnUrl` de sesión no se consume (queda attr huérfano) | `HomeController` ya hace `removeAttribute` tras leerlo; comportamiento existente, intacto |