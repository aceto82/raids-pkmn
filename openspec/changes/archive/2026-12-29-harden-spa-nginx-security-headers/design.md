# Design

## Context

`frontend/nginx.conf` sirve la SPA y proxea API, OAuth2 y Keycloak bajo un único origen (change `add-production-docker-deployment`). Las dos rutas que nginx sirve directamente — `location /` (con fallback a `index.html`) y la de assets con hash (`\.[0-9a-f]{12,}\.(js|css)$`) — solo fijan `Cache-Control`. El backend ya fija sus headers de seguridad explícitamente (change `harden-security-headers`), pero eso solo cubre las rutas proxyeadas. La SPA usa `navigator.geolocation` (`GeolocationService`) y no usa cámara ni micrófono; carga recursos de terceros (tiles de OpenStreetMap, embed de OSM en iframe, geocodificación de Nominatim, sprites de Pokémon). Ver `proposal.md` para la motivación y `specs/production-deployment/spec.md` para el contrato.

## Goals / Non-Goals

**Goals:**

- Fijar explícitamente los headers de seguridad en todas las respuestas que nginx sirve directamente, espejando el conjunto del backend con la excepción necesaria para geolocalización.
- No tocar el contrato de headers de las rutas proxyeadas (backend/Keycloak).
- Verificar el contrato sobre el contenedor real, no solo por inspección del archivo.

**Non-Goals:**

- `Content-Security-Policy` de la SPA: requiere inventario de orígenes (tiles, embed, sprites, Nominatim) y decisiones sobre `frame-src`/`img-src`/`connect-src`; queda para un change propio.
- `Strict-Transport-Security` en nginx y terminación TLS: el despliegue actual es HTTP; el backend ya condiciona HSTS a HTTPS.
- Headers para respuestas de error de las rutas proxyeadas (502/504 de nginx): fuera de alcance; se revisa si se endurecen los timeouts/proxy en otro change.

## Decisions

### D1. Headers por `location` estática, no a nivel `server`

nginx solo hereda `add_header` de un nivel superior si el nivel inferior no define ninguno. Ambas rutas estáticas ya definen `Cache-Control` (con valores distintos: `no-cache` para el index, `public, immutable` para assets), así que un bloque a nivel `server` no llegaría a ninguna de las dos. Los cuatro headers se añaden dentro de cada una de las dos rutas estáticas, junto a su `Cache-Control` existente.

- **Alternativa descartada**: snippet compartido (`include security-headers.conf`) copiado en el `Dockerfile`. Menos duplicación, pero exige tocar el `Dockerfile` para copiar un segundo archivo; con solo dos rutas estáticas, la duplicación explícita es más fácil de auditar y no cambia el build.
- **Alternativa descartada**: `add_header` a nivel `server` sin tocar las rutas. No-op silencioso para las rutas estáticas y, peor, aplicaría también a las proxyeadas (ver D2).

### D2. Las rutas proxyeadas quedan intactas

`/api/`, `/api/v1/raids/stream`, `/oauth2/`, `/logout` y `/realms/` no reciben `add_header`: los headers del upstream (backend o Keycloak) pasan sin duplicación ni sobrescritura. Esto también evita que nginx fije `Permissions-Policy` sobre respuestas de Keycloak, cuya política pertenece a ese servicio.

### D3. `Permissions-Policy` con geolocalización para el propio origen

La política de la SPA es `camera=(), microphone=(), geolocation=(self)`. Copiar la del backend (`geolocation=()`) rompería `navigator.geolocation`, que la aplicación usa para filtrar gimnasios/raids cercanos. Cámara y micrófono no se usan en ningún componente, así que quedan deshabilitados.

- **Alternativa descartada**: omitir `Permissions-Policy` en la SPA. Dejaría la superficie sin política alguna en vez de restringir lo innecesario.

### D4. `always` en los headers de seguridad

Los `add_header` de seguridad llevan `always`, para que también se emitan en respuestas de error de las rutas estáticas (p. ej. un asset inexistente que devuelve 404), no solo en 2xx/3xx. El `Cache-Control` existente no se toca.

### D5. Valores espejo del backend

`X-Frame-Options: DENY` (la SPA nunca se enmarca; espeja al backend), `X-Content-Type-Options: nosniff` y `Referrer-Policy: no-referrer` (la SPA no depende de `Referer` saliente). `X-XSS-Protection` no se añade: el header está deprecado y nginx no tiene equivalente de "desactivado" útil; el backend lo fija en `0` por defecto de Spring Security, pero reproducirlo en nginx no aporta protección.

### D6. Sin `Content-Security-Policy` en esta iteración

Una CSP de la SPA debe admitir al menos: tiles y embed de OpenStreetMap (`img-src`, `frame-src`), sprites externos (`img-src`), Nominatim (`connect-src`) y el origen propio. El embed de OSM se inserta vía `DomSanitizer.bypassSecurityTrustResourceUrl`, y los estilos/scripts son bundles externos, pero una política incorrecta rompe mapas y sprites en producción. Se registra como trabajo futuro con inventario previo de orígenes; el framing ya queda cubierto por `X-Frame-Options: DENY`.

### D7. Verificación sobre el contenedor real

No hay harness de tests para nginx en el repositorio. La verificación se hace construyendo la imagen del frontend, arrancando el contenedor y comprobando con `curl -I`: headers en `/` y en un asset con hash, ausencia de `Content-Security-Policy`/`Strict-Transport-Security`, y `nginx -T` para confirmar que las rutas proxyeadas no recibieron `add_header`. Si el stack completo está disponible, una petición a `/api/` confirma que los headers del backend llegan sin duplicación.

### D8. Corrección del patrón de assets con hash (hallazgo de la verificación)

La verificación en contenedor (D7) reveló que el patrón `"\.[0-9a-f]{12,}\.(js|css)$"` no matchea ningún bundle real: Angular `outputHashing: "all"` genera nombres con guion antes del hash (`main-<hash>.js`, `styles-<hash>.css`, `chunk-<hash>.js`), no con punto, y los hashes son base64url de 8+ caracteres, no hex de 12+. Todos los bundles caían en `location /` con `Cache-Control: no-cache`: la caché inmutable nunca se aplicó (bug preexistente de `add-production-docker-deployment`, fuera del contrato de la spec pero dentro del alcance de la verificación de este change). El patrón se corrige a `"-[A-Za-z0-9_-]{8,}\.(js|css)$"`.

- **Alternativa descartada**: ampliar el patrón para también servir fonts (`media/*.woff2`) con caché inmutable. Fuera del alcance de este change (las fonts no están en el contrato de la spec); queda como trabajo futuro si se desea.
- **Riesgo asumido**: el patrón es más general (cualquier `.js`/`.css` con sufijo hash-like) y, como las locations regex se evalúan antes que las de prefijo, una ruta `/api/...-<hash>.js` teórica iría a esta location en vez del proxy. La API no sirve `.js`/`.css`; el comportamiento anterior tenía la misma clase de riesgo.

## Risks / Trade-offs

- [Una futura tercera ruta estática se añade sin headers] → Mitigación: el comentario junto a los headers documenta la regla (toda ruta servida directamente lleva el bloque); D1 deja la duplicación visible y localizada.
- [`Referrer-Policy: no-referrer` rompe un flujo que dependa del referrer] → Mitigación: la SPA no lee `document.referrer` ni envía `Referer` a ningún backend propio; los enlaces externos se abren con `target="_blank"` y no requieren referrer.
- [CSP diferida se olvida] → Mitigación: D6 y el escenario de spec que fija la ausencia de CSP dejan el disparador explícito para un change propio.
- [`geolocation=(self)` se interpreta mal en algún navegador] → Mitigación: es la sintaxis estándar de allowlist de `Permissions-Policy`; la verificación incluye comprobar el valor exacto en la respuesta.

## Migration Plan

1. Añadir los headers a las dos rutas estáticas de `frontend/nginx.conf` (sin tocar rutas proxyeadas ni `Cache-Control`).
2. Verificar con la imagen construida (D7) y corregir si algún header falta o duplica.
3. Despliegue: rebuild de la imagen del frontend y recreación del contenedor; sin cambios de variables ni de compose. Rollback: revertir `nginx.conf` y reconstruir la imagen (no hay estado persistente ni migración de datos).
