# Spec Delta

## ADDED Requirements

### Requirement: Headers de seguridad explícitos
El sistema SHALL enviar en cada respuesta los headers de seguridad `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` deshabilitando cámara, micrófono y geolocalización, además de `Cache-Control` sin almacenamiento en caché y `X-XSS-Protection` desactivado.

#### Scenario: Respuesta HTTP con headers de seguridad
- **WHEN** un user-agent realiza una petición HTTP al backend, autenticada o no
- **THEN** la respuesta SHALL incluir `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Permissions-Policy` con `camera=()`, `microphone=()` y `geolocation=()`, `Cache-Control: no-cache, no-store, max-age=0, must-revalidate` y `X-XSS-Protection: 0`

#### Scenario: Petición HTTP sin HSTS
- **WHEN** un user-agent realiza una petición sobre HTTP (sin TLS)
- **THEN** la respuesta SHALL no incluir el header `Strict-Transport-Security`

#### Scenario: Petición HTTPS con HSTS
- **WHEN** un user-agent realiza una petición sobre HTTPS
- **THEN** la respuesta SHALL incluir `Strict-Transport-Security` con `max-age=31536000` e `includeSubDomains`

#### Scenario: Respuesta sin Content-Security-Policy
- **WHEN** un user-agent realiza cualquier petición al backend, incluida la documentación de API
- **THEN** la respuesta SHALL no incluir el header `Content-Security-Policy`
