# Spec Delta

## ADDED Requirements

### Requirement: Headers de seguridad en las respuestas estáticas de la SPA
El sistema SHALL enviar en las respuestas servidas directamente por nginx (documentos de la SPA y assets estáticos) los headers de seguridad `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` con cámara y micrófono deshabilitados y geolocalización permitida solo para el propio origen.

#### Scenario: Respuesta de la SPA con headers de seguridad
- **WHEN** un user-agent solicita una ruta de la SPA o un asset estático con hash a través de nginx
- **THEN** la respuesta SHALL incluir `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` con `camera=()`, `microphone=()` y `geolocation=(self)`

#### Scenario: Rutas proxyeadas sin headers de nginx
- **WHEN** un user-agent solicita una ruta proxyeada (`/api/`, `/api/v1/raids/stream`, `/oauth2/`, `/logout` o `/realms/`)
- **THEN** la respuesta SHALL no duplicar ni sobrescribir los headers de seguridad que envían el backend o Keycloak

#### Scenario: Respuesta estática sin Content-Security-Policy ni HSTS
- **WHEN** un user-agent solicita una ruta de la SPA o un asset estático sobre HTTP
- **THEN** la respuesta SHALL no incluir `Content-Security-Policy` ni `Strict-Transport-Security`
