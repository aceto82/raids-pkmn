# Tasks

## 1. Headers en las rutas estáticas

- [x] 1.1 Corregir el patrón de la ruta de assets con hash a `location ~* "-[A-Za-z0-9_-]{8,}\.(js|css)$"` (el original `\.[0-9a-f]{12,}` no matcheaba los bundles de Angular, hallazgo de la verificación) y añadirle los headers `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy: camera=(), microphone=(), geolocation=(self)` con `always`, sin tocar su `Cache-Control` — verificar que `nginx -t` valida la configuración.
- [x] 1.2 Añadir el mismo bloque de headers a la ruta SPA (`location /`), sin tocar su `Cache-Control` — verificar que `nginx -t` valida la configuración y que las rutas proxyeadas (`/api/`, `/api/v1/raids/stream`, `/oauth2/`, `/logout`, `/realms/`) no recibieron ningún `add_header` (inspección con `nginx -T` o revisión del diff).

## 2. Verificación sobre el contenedor real

- [x] 2.1 Construir la imagen del frontend y arrancar el contenedor — verificar que el build completa y el contenedor sirve la SPA en el puerto 8080.
- [x] 2.2 Comprobar con `curl -I` sobre `/` y sobre un asset con hash (`main-<hash>.js`, `styles-<hash>.css`, `chunk-<hash>.js`) que la respuesta incluye los cuatro headers con los valores exactos de la spec (`DENY`, `nosniff`, `no-referrer`, `camera=(), microphone=(), geolocation=(self)`) y no incluye `Content-Security-Policy` ni `Strict-Transport-Security`; y que el asset con hash recibe `Cache-Control: public, immutable` (caché inmutable restaurada).
- [x] 2.3 Si el stack completo está disponible, comprobar con `curl -I` sobre una ruta de `/api/` que los headers del backend llegan sin duplicación — verificar que no aparecen dos veces el mismo header de seguridad.

## 3. Verificación final

- [x] 3.1 Ejecutar `openspec validate harden-spa-nginx-security-headers --strict` y verificar que el change valida sin errores ni advertencias.

## Workflow follow-up

- Archivar el change tras la revisión, con `openspec archive harden-spa-nginx-security-headers`.
