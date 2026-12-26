# Tasks

## 1. Headers de seguridad explícitos

- [x] 1.1 Revisar los skills `java-springboot` y `springboot-security` y verificar la firma de la DSL lambda de `headers()` en la versión de Spring Security que resuelve Spring Boot 4.1.1, verificando que la compilación acepta las llamadas planificadas en `design.md` D1
- [x] 1.2 Añadir el bloque `headers()` explícito en `KeycloakSecurityConfig.filterChain` (frame DENY, nosniff, `Referrer-Policy: no-referrer`, `Permissions-Policy` con cámara/micrófono/geolocalización deshabilitados y HSTS, `X-XSS-Protection`, `Cache-Control` con `withDefaults()`), con un comentario que documente la ausencia deliberada de CSP y el condicionamiento de HSTS a HTTPS, verificando que `mvn -q -pl backend test -Dtest=KeycloakSecurityConfigTest` compila y pasa
- [x] 1.3 Extender `KeycloakSecurityConfigTest` con un test que aserte en una respuesta HTTP los valores de `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy`, `Cache-Control` y `X-XSS-Protection`, y la ausencia de `Strict-Transport-Security` y `Content-Security-Policy`, verificando que el test pasa
- [x] 1.4 Añadir un test que aserte `Strict-Transport-Security` con `max-age=31536000` e `includeSubDomains` cuando la petición se hace sobre HTTPS (verificando que MockMvc propague `request.isSecure()`; si el harness no lo permite, documentar el bloqueo en el propio test en vez de debilitar la aserción), verificando que el test pasa

## 2. Verificación

- [x] 2.1 Ejecutar la suite completa del backend (`mvn test` en `backend/`) y verificar que no hay regresiones fuera de `KeycloakSecurityConfigTest`
- [x] 2.2 Ejecutar `openspec validate harden-security-headers --strict` y verificar que el change valida sin errores ni warnings

## Workflow follow-up

- Archivar el change una vez satisfechos los requisitos de revisión del proyecto.
