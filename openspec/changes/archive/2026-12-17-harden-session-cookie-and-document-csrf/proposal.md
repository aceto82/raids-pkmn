# Proposal

## Why

`KeycloakSecurityConfig` desactiva CSRF en `/api/**` (`.csrf(...ignoringRequestMatchers("/api/**"))`)
autenticando por cookie de sesión (JSESSIONID) — hallazgo B5 del informe de revisión
consolidada. El análisis de la superficie real muestra que la exposición es estrecha:

- `POST /api/v1/raids` exige cuerpo JSON: un formulario cross-origin no puede fijar
  `Content-Type: application/json` (request simple → 415/400) y `fetch` con JSON fuerza
  preflight → bloqueado por la whitelist CORS.
- `DELETE /api/v1/raids/{id}` y `DELETE .../confirm` no son alcanzables por formularios
  (HTML no soporta DELETE; `HiddenHttpMethodFilter` está deshabilitado — verificado en el
  bytecode de Spring Boot 4.1.1 — ni por `fetch` DELETE, que fuerza preflight).
- Solo `POST /api/v1/raids/{id}/confirm` (sin body ni `consumes`) es alcanzable por un
  formulario cross-origin simple, y sólo si el navegador envía la cookie cross-site —
  lo cual contradice el default Lax vigente en todos los navegadores modernos — y el
  atacante conoce el UUID de una raid activa. Impacto: la víctima queda "confirmada"
  (menor: social/spam, sin fuga de datos ni acción destructiva).
- `POST /logout` sí queda cubierto por CSRF (la exclusión es sólo `/api/**`); el vector
  de logout forzado es `GET /logout` por navegación top-level (hallazgo menor ya
  anotado en el informe, fuera del alcance de este change).

Además, la app ya asume implícitamente un **despliegue same-site** entre frontend y API:
sin `SameSite` explícito, la cookie se comporta como Lax y los XHR cross-site no la
llevarían (un despliegue cross-site ya estaría roto hoy, con 401 generalizado, antes de
considerar CSRF). La opción elegida frente a tokens CSRF completos (opción B) o Bearer
(opción C) es **hacer explícita y documentada la premisa**: coste cero, sin cambio de
comportamiento en las topologías soportadas, y cierra la reliance en defaults del
navegador. Tokens CSRF sólo se justificarían si el despliegue se vuelve cross-site (ahí
`SameSite=None` + tokens pasarían de defensa a requisito) o si el modelo de amenaza
escala; Bearer está desproporcionado (SSE no puede mandar headers).

## What Changes

- **Config explícita de la cookie de sesión** en `application.yml`:
  `server.servlet.session.cookie.same-site: lax` y `server.servlet.session.cookie.http-only: true`
  (este último ya es default de Boot; se explicita para auto-documentar), con comentario
  que deje constar la premisa same-site.
- **Javadoc de la decisión CSRF** en `KeycloakSecurityConfig` (ya en el paquete `security`
  tras el refactor `450f0ca`): por qué `/api/**` excluye CSRF, las premisas que lo hacen
  aceptable (gating por content-type y preflight CORS, `HiddenHttpMethodFilter` off,
  superficie viva acotada a `POST /{id}/confirm` de impacto menor, cookie Lax), y el
  disparador para revisitarlo (despliegue cross-site → `SameSite=None` + tokens CSRF).
- **Test de los atributos de la cookie**: verificar en el flujo de login existente
  (`KeycloakSecurityConfigTest`) que la JSESSIONID se emite con `SameSite=Lax` y `HttpOnly`.
- **Sin cambios** de frontend, de API ni de esquema. No se activan tokens CSRF ni se
  restringe el logout a POST (queda como follow-up separado del informe).

**Fuera de alcance:** tokens CSRF (opción B), Bearer tokens (opción C), restricción de
logout a POST, flag `secure` de la cookie para prod HTTPS (depende del despliegue real,
otro hallazgo del informe), heartbeat SSE.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `backend-api-security`: requirement nuevo — la cookie de sesión se emite con atributos
  `SameSite=Lax` y `HttpOnly` explícitos, bajo la premisa de despliegue same-site entre
  frontend y API. El requirement existente "Cross-origin session support" no cambia: los
  requests cross-origin same-site de los orígenes permitidos siguen llevando la sesión.

## Impact

- **Backend**:
  - `backend/src/main/resources/application.yml`: dos propiedades bajo `server.servlet.session.cookie`.
  - `backend/src/main/java/com/raids/pkmn/security/KeycloakSecurityConfig.java`: javadoc
    de la decisión (sin cambio de comportamiento).
- **Tests**: `KeycloakSecurityConfigTest` — aserción de los atributos de la cookie en el
  flujo de login (vía header `Set-Cookie`, robusto ante cualquier API de aserción).
- **Verificación**: suite completa verde (`mvn test`); el comportamiento efectivo es el
  mismo que el default Lax actual, de modo que no hay regresión esperable.
- **Riesgo**: mínimo. Config + docs + test; ningún cambio de lógica. La limitación
  conocida (despliegues cross-site no soportados) ya existía y queda documentada, no
  introducida.
