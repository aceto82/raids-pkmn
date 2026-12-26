# Design

## Context

`KeycloakSecurityConfig.filterChain` (backend, Spring Boot 4.1.1 / Spring Security 7) configura CORS, CSRF, autorización, OAuth2 y logout, pero nunca invoca `headers()`. Al no llamarlo, `HttpSecurityConfiguration` aplica `headers(withDefaults())`, que habilita por construcción `X-Content-Type-Options`, `X-XSS-Protection` (desactivado), `Cache-Control`, HSTS y `X-Frame-Options: DENY`, y no habilita `Content-Security-Policy`, `Referrer-Policy` ni `Permissions-Policy`. El backend es una API JSON consumida por una SPA Angular separada; sirve además redirecciones (`HomeController`) y documentación pública de Swagger UI. No hay terminación TLS ni proxy en el repositorio (`server.port: 8080`, sin `server.forward-headers-strategy` ni cookie `Secure`). Ver `proposal.md` para la motivación y `specs/backend-api-security/spec.md` para el contrato.

## Goals / Non-Goals

**Goals:**

- Hacer explícito y testeable el conjunto de headers de seguridad que el backend envía.
- Añadir los headers que hoy faltan y que no dependen del transporte (`Referrer-Policy`, `Permissions-Policy`).
- Dejar documentadas las dos decisiones que no son "añadir el header por defecto": HSTS condicionado a HTTPS y ausencia de CSP.

**Non-Goals:**

- Preparar despliegue HTTPS: sin `forward-headers-strategy`, sin cookie `Secure` y sin `preload` de HSTS.
- Fijar `Content-Security-Policy` (ni global ni por ruta) ni `Cross-Origin-*` policies.
- Configurar los headers desde `SecurityProperties` / `application.yml`: son constantes de endurecimiento, no ajustes de despliegue.
- Cambios en el frontend (el CSP de la SPA, si se quiere, es su responsabilidad).

## Decisions

### D1. Un único bloque `headers()` en la cadena existente, con la DSL lambda

Se añade `.headers(headers -> ...)` dentro de `filterChain`, junto a `cors()`/`csrf()`, usando las variantes lambda de Spring Security 7 (`frameOptions(f -> f.deny())`, `referrerPolicy(rp -> rp.policy(ReferrerPolicy.NO_REFERRER))`, `permissionsPolicy(pp -> pp.policy("camera=(), microphone=(), geolocation=()"))` y `Customizer.withDefaults()` para HSTS, `X-XSS-Protection`, `Cache-Control` y `X-Content-Type-Options`). Una segunda `SecurityFilterChain` no aporta nada: todos los headers aplican igual a `/api/**`, a las redirecciones y a Swagger UI.

- **Alternativa descartada**: no tocar la configuración y solo añadir tests sobre los defaults. Dejaría `Referrer-Policy` y `Permissions-Policy` ausentes y el hallazgo seguiría siendo una dependencia implícita.
- **Alternativa descartada**: headers por configuración tipada en `SecurityProperties`. Añadiría superficie de validación para valores que nunca deben variar por entorno; si un despliegue necesita otro valor, se cambia el código, no la config.

### D2. HSTS explícito pero condicionado a HTTPS

`hsts(Customizer.withDefaults())` conserva el `SecureRequestMatcher` por defecto: `Strict-Transport-Security: max-age=31536000; includeSubDomains` solo en requests HTTPS. Escribirlo explícitamente fija el contrato sin cambiar el comportamiento actual (sobre HTTP no se emite, como debe ser: los navegadores ignoran HSTS en HTTP y enviarlo incondicionalmente sería engañoso).

- **Alternativa descartada**: HSTS incondicional + `server.forward-headers-strategy=native` + cookie `Secure`. Correcto solo si existe un proxy TLS delante; hoy no existe, y la cookie `Secure` rompería el login en el desarrollo HTTP actual.
- **Disparador de revisita**: cuando se despliegue detrás de terminación TLS, añadir `forward-headers-strategy` y `Secure` a la cookie de sesión en un change propio, y evaluar `preload`.

### D3. Sin `Content-Security-Policy`

La API no renderiza documentos propios: responde JSON, redirige al frontend y expone Swagger UI. Una CSP global (`default-src 'self'`, por ejemplo) depende de los assets de la librería de Swagger y puede romper la documentación pública; una CSP solo para `/api/**` exigiría una segunda cadena de filtros o un `HeaderWriter` con `RequestMatcher` para un beneficio marginal sobre respuestas JSON. El framing ya queda bloqueado con `X-Frame-Options: DENY`. La ausencia se documenta con un comentario en `KeycloakSecurityConfig` y un escenario de spec que la fija.

- **Alternativa descartada**: CSP global compatible con Swagger. Frágil ante cambios de la librería de documentación.
- **Alternativa descartada**: CSP estricta solo en `/api/**`. Complejidad (segunda cadena / writer con matcher) desproporcionada para el beneficio.

### D4. `Permissions-Policy` y `Referrer-Policy` restrictivos por defecto

`Referrer-Policy: no-referrer` (el backend no tiene necesidad de referrer saliente; las redirecciones a Keycloak/frontend no lo requieren) y `Permissions-Policy: camera=(), microphone=(), geolocation=()` (la API no usa ninguna de estas capacidades; el frontend, si alguna vez las necesitara, las declara en su propia política al ser un origen distinto).

### D5. Tests que fijan el contrato, no la implementación

Se extiende `KeycloakSecurityConfigTest` (MockMvc sobre la configuración real) asertando headers de respuesta en una petición HTTP y, con el esquema de la petición en HTTPS, la presencia de HSTS; además, la ausencia de HSTS en HTTP y de CSP. Así, un cambio futuro de defaults de Spring Security que altere el conjunto lo detecta la suite. La aserción de HTTPS debe verificar que MockMvc propague `request.isSecure()` (p. ej. con `MockHttpServletRequest`/`MockMvcRequestBuilders` con esquema https); si el harness no lo permite, el test de HSTS se marca como pendiente con justificación en vez de debilitarse.

## Risks / Trade-offs

- [Un cambio de defaults en una futura versión de Spring Security altera un header fijado] → Mitigación: los tests de D5 pinnean valores, no solo presencia; el fallo será visible en CI.
- [Una CSP futura del frontend se confunda con la del backend] → Mitigación: D3 y el comentario en el código dejan claro que el CSP pertenece a la SPA.
- [El despliegue productivo termine detrás de un proxy TLS sin `forward-headers-strategy`, y HSTS/cookie dejen de funcionar] → Mitigación: el disparador de D2 está registrado; es deuda conocida y aceptada para el despliegue actual, no un descuido.
- [`X-XSS-Protection: 0` explícito parezca "debilitar" seguridad] → Mitigación: es el valor por defecto de Spring Security y el header está deprecado en los navegadores modernos; fijarlo con `withDefaults()` solo lo hace visible.

## Migration Plan

Sin migración: el cambio es aditivo en cabeceras de respuesta y no afecta a datos, esquema ni configuración. Despliegue: sustituir el artefacto del backend. Rollback: revertir el commit; no hay estado que restaurar.

## Open Questions

Ninguna. Las dos decisiones con impacto (HSTS y CSP) están resueltas; lo único diferido es verificar durante la implementación la firma exacta de la DSL lambda en la versión de Spring Security que resuelve Boot 4.1.1.
