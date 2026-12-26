# Proposal

## Why

La cadena de filtros de seguridad de `KeycloakSecurityConfig` no invoca `headers()`: los headers de seguridad que hoy se envían dependen implícitamente de los defaults de Spring Security, sin que el proyecto los haya decidido, documentado ni fijado con tests (hallazgo "Headers de seguridad no explícitos" del informe de revisión `revisiones/2026-12-23-informe-revision-backend.md`). Además, tres headers relevantes (`Referrer-Policy`, `Permissions-Policy` y `Content-Security-Policy`) no son defaults y hoy no se envían. Explicitar la configuración convierte un comportamiento accidental en un contrato verificable, y deja registrado por qué HSTS y CSP quedan como están.

## What Changes

- `KeycloakSecurityConfig.filterChain` invoca `headers()` de forma explícita, fijando: `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Permissions-Policy` restrictiva (cámara, micrófono y geolocalización deshabilitados), y `Strict-Transport-Security`, `X-XSS-Protection` y `Cache-Control` con sus valores por defecto de Spring Security.
- HSTS se mantiene condicionado a requests HTTPS (`max-age` de un año, `includeSubDomains`): no se añade `server.forward-headers-strategy` ni la cookie de sesión `Secure`, porque hoy no existe terminación TLS ni proxy en el repositorio y el despliegue de desarrollo es HTTP. Queda registrado como disparador de revisita cuando exista terminación HTTPS.
- No se fija `Content-Security-Policy` en el backend: la API devuelve JSON y redirecciones y el frontend Angular es una aplicación separada; una CSP global rompería la documentación pública de Swagger UI. La decisión y su justificación quedan documentadas en el código y en el design.
- Tests de integración que fijan el contrato de headers (presencia y valores, ausencia de HSTS sobre HTTP y ausencia de CSP), sin cambios de comportamiento funcional ni de API.
- Sin cambios en `SecurityProperties`, `application.yml`, el frontend ni en las dependencias.

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `backend-api-security`: se añade el requisito "Headers de seguridad explícitos" que fija qué headers de seguridad envía el backend, su condicionamiento de HSTS a HTTPS y la ausencia deliberada de `Content-Security-Policy`.

## Impact

- **Código afectado**: `backend/src/main/java/com/raids/pkmn/security/KeycloakSecurityConfig.java` (única clase de producción) y `backend/src/test/java/com/raids/pkmn/security/KeycloakSecurityConfigTest.java` (tests).
- **API / contrato**: ningún endpoint cambia de forma ni de comportamiento; solo se añaden cabeceras de respuesta. Sin cambios breaking.
- **Dependencias y despliegue**: ninguna nueva; no se requiere infraestructura adicional ni variables de entorno.
- **Frontend**: no requiere cambios (las cabeceras nuevas no restringen ningún flujo del cliente Angular).
