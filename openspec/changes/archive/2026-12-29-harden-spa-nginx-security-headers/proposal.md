# Proposal

## Why

Las respuestas estáticas de la SPA servidas por nginx (`frontend/nginx.conf`) solo fijan `Cache-Control`: no envían ningún header de seguridad. El backend ya fija los suyos de forma explícita (change `harden-security-headers`), pero las rutas proxyeadas (`/api/`, `/oauth2/`, `/realms/`, `/logout`) no cubren las respuestas que nginx sirve directamente — `index.html` y los bundles JS/CSS con hash. La SPA queda así sin protección contra framing (clickjacking), MIME-sniffing ni fuga de referrer, y el contrato de headers de la aplicación queda incompleto en el único origen público del despliegue.

## What Changes

- `frontend/nginx.conf` fija de forma explícita, en las respuestas servidas directamente por nginx (documentos de la SPA y assets estáticos con hash), los headers de seguridad `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` restrictiva, espejando el conjunto ya fijado en el backend con una excepción deliberada: la geolocalización se permite para el propio origen (`geolocation=(self)`) porque la SPA usa `navigator.geolocation` (`GeolocationService`), mientras que cámara y micrófono quedan deshabilitados (la aplicación no los usa).
- Los headers se aplican solo a las rutas estáticas servidas por nginx; las rutas proxyeadas (`/api/`, `/api/v1/raids/stream`, `/oauth2/`, `/logout`, `/realms/`) quedan fuera, porque ya reciben los headers del backend o de Keycloak y duplicarlos desde nginx rompería el contrato fijado por `harden-security-headers`.
- Corrección del patrón de la ruta de assets con hash: el regex original (`\.[0-9a-f]{12,}`) no matcheaba los nombres que genera Angular (`main-<hash>.js`, `styles-<hash>.css`, `chunk-<hash>.js`), por lo que la caché inmutable nunca se aplicaba; se ajusta a `-[A-Za-z0-9_-]{8,}\.(js|css)$` (hallazgo de la verificación sobre el contenedor, design D8).
- No se fija `Content-Security-Policy` en esta iteración: la SPA carga recursos de terceros (tiles e imágenes de OpenStreetMap, sprites de Pokémon, geocodificación de Nominatim) y una política correcta exige un inventario previo de orígenes; queda registrada como trabajo futuro con su propio change.
- No se añade `Strict-Transport-Security` en nginx: el despliegue actual es HTTP y la terminación TLS no existe; el backend ya condiciona HSTS a HTTPS vía `SecureRequestMatcher`.
- Verificación del contrato sobre el contenedor real (build de la imagen del frontend, `nginx -t` y respuestas `curl` a una ruta de la SPA y a un asset con hash), sin cambios de comportamiento funcional ni de API.

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `production-deployment`: se añade el requisito "Headers de seguridad en las respuestas estáticas de la SPA" que fija qué headers de seguridad envía nginx en las rutas servidas directamente, su exclusión de las rutas proxyeadas y la ausencia deliberada de `Content-Security-Policy` y de HSTS en esta iteración.

## Impact

- **Código afectado**: `frontend/nginx.conf` (único archivo de producción). Sin cambios en el backend, en el frontend Angular ni en `docker-compose*.yml`.
- **API / contrato**: ningún endpoint cambia de forma ni de comportamiento; solo se añaden cabeceras de respuesta a las rutas estáticas de la SPA. Sin cambios breaking.
- **Dependencias y despliegue**: ninguna nueva; no se requieren variables de entorno ni infraestructura adicional. La imagen del frontend se reconstruye con el mismo `Dockerfile`.
- **Riesgo**: bajo si la excepción de geolocalización se respeta. Los headers elegidos no restringen ningún flujo actual de la SPA (no se enmarca ni depende de `Referer`); copiar `Permissions-Policy` del backend sin más rompería `navigator.geolocation`, por lo que la política de la SPA es `camera=(), microphone=(), geolocation=(self)`. No se usa `getUserMedia` ni `MediaDevices` en ningún componente.
