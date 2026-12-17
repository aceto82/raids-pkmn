# Design

## Context

Ver `proposal.md` — Why para la motivación (hallazgo B5 del informe consolidado).
Hechos verificados sobre el código que moldean el enfoque:

- `KeycloakSecurityConfig` (paquete `security` tras el refactor `450f0ca`) desactiva CSRF
  sólo en `/api/**`; el resto de la app (incluido `/logout`) mantiene la protección CSRF
  de Spring Security.
- La cookie de sesión no tiene `SameSite` explícito: se comporta como Lax (default de
  todos los navegadores modernos), con HttpOnly (default de Boot) y sin `Secure`.
- `HiddenHttpMethodFilter` está deshabilitado (verificado en el bytecode de Spring Boot
  4.1.1: `@ConditionalOnBooleanProperty` sin `matchIfMissing`, propiedad ausente en el
  yml) → los formularios no pueden spoofear DELETE.
- El XSRF integrado de Angular 22 sólo añade `X-XSRF-TOKEN` a requests **same-origin**
  (verificado en `@angular/common`): SPA(4200)→API(8080) es cross-origin, así que la
  protección nativa de Angular no dispara en esta app; cualquier token CSRF requeriría un
  interceptor custom que lea la cookie (legible sólo same-host, ya que las cookies ignoran
  puertos pero no hosts).
- El spec `backend-api-security` exige "Cross-origin session support" (la cookie viaja en
  requests de los orígenes permitidos) y no dice nada sobre CSRF ni SameSite.
- Frontend: `credentials.interceptor.ts` (`withCredentials: true` en todo) y EventSource
  con credenciales.

## Goals / Non-Goals

**Goals:**

- Hacer explícita y verificable la premisa same-site: `SameSite=Lax` y `HttpOnly` en la
  configuración, no delegados al default del navegador.
- Documentar en el código la decisión de excluir `/api/**` de CSRF, sus premisas y el
  disparador para revisitarla.
- Cubrir los atributos de la cookie con un test.

**Non-Goals:**

- Activar tokens CSRF (`CookieCsrfTokenRepository` + interceptor Angular custom): opción B,
  descartada por ahora (superficie viva mínima, coste medio, topología-dependiente).
- Bearer tokens (opción C): desproporcionado; SSE no puede mandar headers.
- Restringir el logout a POST, flag `secure` para prod, heartbeat SSE: follow-ups separados
  del informe.
- Cambios de frontend o de API.

## Decisions

### D1. `server.servlet.session.cookie.same-site: lax` explícito

Mismo comportamiento efectivo que el default Lax actual en las topologías soportadas, pero
la premisa queda declarada en config (no reliance en el navegador) y protegida de
regresiones futuras (p. ej. alguien poniendo `None` para un widget cross-domain).

**Alternativas descartadas:**

- `strict`: bloquearía también las navegaciones top-level entrantes desde enlaces
  externos (link compartido → primera navegación sin sesión → re-dance de login); premia
  la UX de "link de WhatsApp al app" que es el flujo normal de esta app.
- Dejarlo implícito (status quo): la premisa vive sólo en el comportamiento de los
  navegadores; justo lo que este change quiere eliminar.
- `none`: requerido para despliegues cross-site, pero es la combinación que SÍ expone
  CSRF en todos los navegadores; sin tokens CSRF sería un retroceso de seguridad.

### D2. `http-only: true` explícito

Ya es el default de Boot; se explicita para que la config lea como contrato completo de
la cookie (SameSite + HttpOnly) y no como dos propiedades sueltas.

### D3. Documentar la decisión CSRF en javadoc, no activar tokens

La superficie viva de CSRF hoy es `POST /api/v1/raids/{id}/confirm` (impacto menor, exige
navegador que rompa el default Lax + UUID de raid activa); el resto de mutaciones está
gateado por content-type/preflight o inalcanzable por formularios. Activar tokens
requeriría un interceptor Angular custom (el nativo no aplica cross-origin) y la cookie
de token sólo es legible same-host → frágil y topología-dependiente. El javadoc deja
constante: la exclusión, las premisas, y el disparador (despliegue cross-site o escalada
del modelo de amenaza → entonces `SameSite=None` + tokens CSRF, o Bearer, son requisito).

### D4. Test de los atributos contra Tomcat embebido (RANDOM_PORT), no MockMvc

Los atributos sólo son observables contra el contenedor real: MockMvc no emite
`Set-Cookie: JSESSIONID` (la emite el contenedor servlet al crear la sesión), de modo
que el flujo de login de `KeycloakSecurityConfigTest` (MockMvc) no puede asertarlos —
limitación descubierta durante la implementación, que sustituye al enfoque inicial de
asertar en ese flujo.

Test nuevo (`SessionCookieAttributesTest`, paquete `security`) con
`webEnvironment = RANDOM_PORT`: una petición GET a `/oauth2/authorization/keycloak`
(crea la sesión con state/nonce del flujo OIDC y responde 302; la redirección no se
sigue) y aserción sobre el header `Set-Cookie` crudo: contiene `JSESSIONID`,
`SameSite=Lax` y `HttpOnly`. Robusto: no depende de la API de aserción de cookies de
Spring. Coste: un contexto y contenedor adicionales, patrón ya establecido en la suite.

### D5. Sin cambios de frontend

`withCredentials` y el resto del flujo no se tocan; Lax explícito es idéntico en la
práctica al default vigente.

## Risks / Trade-offs

- [Ningún cambio funcional] → Config + javadoc + test; el comportamiento efectivo no
  cambia en las topologías soportadas.
- [Despliegue cross-site futuro] → Ya no funciona hoy (Lax bloquea los XHR cross-site);
  este change no lo introduce, lo documenta. El disparador para tokens CSRF queda escrito
  en el javadoc.
- [Test acoplado al flujo de login] → Si el flujo OIDC de test cambia, la aserción se
  adapta; el header `Set-Cookie` es la fuente de verdad en cualquier caso.

## Migration Plan

Sin migración: sólo config, javadoc y test. Rollback = retirar las dos propiedades del
yml (el default Lax vigente devuelve el comportamiento anterior idéntico).
