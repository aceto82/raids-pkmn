# Design

## Context

Ver proposal.md (Why). Estado actual verificado en código:

- `KeycloakSecurityConfig` define `anyRequest().authenticated()` y un
  `logoutRequestMatcher` que acepta GET y POST en `/logout`. CSRF está excluido solo
  para `/api/**`. La cookie de sesión es `SameSite=Lax` + `HttpOnly` (cambio
  harden-session-cookie-and-document-csrf), bajo la premisa documentada de despliegue
  same-site.
- El frontend llama al logout con `window.location.href = backendUrl + "/logout"`
  (`header.component.ts`): una navegación GET de primer nivel.
- Los 4 controllers llevan `@PreAuthorize("isAuthenticated()")` (9 anotaciones)
  redundante con la filter chain; `@EnableMethodSecurity` está activo pero no hay
  reglas por rol en ningún sitio.
- `RaidCleanupJob` usa `@Scheduled(fixedRate = ONE_HOUR_MILLIS)` sin `initialDelay`:
  la primera ejecución ocurre inmediatamente en cada arranque.
- `RaidEvent` es `record(String type, Object data)` con factorías estáticas;
  `RaidEventStreamRegistry.broadcast` consume `type()` (nombre del evento SSE) y
  `data()` (payload serializado a JSON). Hay 3 eventos: `raid_created` (data =
  `RaidResponse`), `raid_attendance_changed` (data = `AttendancePayload`),
  `raid_deleted` (data = `DeletedPayload`).
- `pom.xml` declara `spring-data-commons` explícito sin comentario; llega
  transitivamente con `spring-boot-starter-data-jpa`.
- Tests afectados: `KeycloakSecurityConfigTest` (2 tests de logout con
  `get("/logout")`), `RaidEventStreamRegistryTest` y `RaidServiceTest` (comparan
  `data()` con `AttendancePayload`/`DeletedPayload`).

## Goals / Non-Goals

**Goals:**

- Una única fuente de verdad de autorización a nivel URL.
- Logout no procesable por GET, sin perder el single sign-out real con Keycloak.
- Limpieza de retención sin barrido inmediato en cada arranque.
- `RaidEvent` modelado con el conjunto cerrado que realmente es (sealed), sin cambio
  de formato en el cable.
- Pom sin dependencias redundantes.

**Non-Goals:**

- No se toca `equals`/`hashCode` de `Gym`/`Raid` (fuera de alcance, ver proposal).
- No se introducen reglas de autorización por rol ni tokens Bearer (la decisión CSRF
  vigente se documentó en harden-session-cookie-and-document-csrf con su disparador
  para revisitarla; este change no lo reabre).
- No se cambian los formatos de los eventos SSE ni ningún otro contrato de API.

## Decisions

### D1. Logout: matcher POST-only + exclusión de CSRF + form POST en el frontend

Tres piezas que solo tienen sentido juntas:

1. **Backend — matcher solo POST**: `logoutRequestMatcher` pasa a aceptar únicamente
   `PathPatternRequestMatcher.pathPattern(HttpMethod.POST, LOGOUT_PATH)`. GET
   `/logout` deja de casar con el `LogoutFilter`; para un usuario autenticado cae al
   `DispatcherServlet` sin handler (404) y para uno no autenticado recibe 401 por el
   entry point. En ninguno de los dos casos se invalida la sesión, que es lo que
   exige el spec delta.
2. **Backend — `/logout` fuera de CSRF**: se amplía
   `csrf.ignoringRequestMatchers` para incluir `/logout`, con la misma premisa ya
   documentada para `/api/**`: bajo `SameSite=Lax` un formulario cross-site no lleva
   la cookie de sesión, así que el logout forzado cross-site falla por sí solo
   (no hay sesión que invalidar); el vector residual (atacante same-site) ya está
   aceptado en el modelo de amenaza vigente.
   *Alternativa descartada*: mantener CSRF en `/logout` y que el frontend mande el
   token. El `CookieCsrfTokenRepository` genera la cookie de forma lazy (solo al
   acceder al token) y este backend no tiene página server-side que la fuerce; haría
   falta maquinaria extra (filtro o endpoint de obtención de token) para un beneficio
   cubierto por `SameSite=Lax`.
3. **Frontend — form POST oculto**: `header.component.ts` construye un `<form
   method="post">` hacia `${environment.backendUrl}/logout` y lo envía. La
   navegación de primer nivel conserva la cadena de redirects que sostiene el SLO:
   backend invalida la sesión → 302 al `end_session_endpoint` de Keycloak (con
   `id_token_hint`) → 302 a `post_logout_redirect_uri` (frontend).
   *Alternativa descartada*: `HttpClient.post()` — la cadena de redirects a Keycloak
   ocurriría dentro del XHR (la última pierna es cross-origin y choca con CORS) y el
   navegador no volvería al frontend.

Los 2 tests de logout de `KeycloakSecurityConfigTest` pasan de `get` a `post`; como
`/logout` queda fuera de CSRF, no necesitan token.

### D2. Quitar `@PreAuthorize` y dejar la filter chain como única fuente de verdad

Se eliminan las 9 anotaciones y sus imports. La cobertura queda en
`anyRequest().authenticated()`. *Alternativa descartada*: mantenerlas como defensa en
profundidad — dos mecanismos que dicen lo mismo derivan; si en el futuro aparece una
regla por rol, se introduce method security en ese momento (ya habilitado con
`@EnableMethodSecurity`) y las anotaciones recuperan su razón de ser.

### D3. `RaidCleanupJob` con `initialDelay`

`@Scheduled(fixedRate = ONE_HOUR_MILLIS, initialDelay = ONE_HOUR_MILLIS)`. La limpieza
sigue siendo idempotente; lo único que cambia es que no hay barrido en el arranque.
No se añade test dedicado al job: su comportamiento relevante (qué borra) ya se prueba
en `RaidServiceTest.cleanupExpired*` y la anotación no es unit-testeable con valor.

### D4. `RaidEvent` como sealed interface

```java
public sealed interface RaidEvent {
    String type();
    Object data();

    record Created(RaidResponse raid) implements RaidEvent { ... }
    record AttendanceChanged(UUID raidId, int confirmedCount) implements RaidEvent { ... }
    record Deleted(UUID raidId) implements RaidEvent { ... }

    static RaidEvent created(RaidResponse raid) { ... }
    static RaidEvent attendanceChanged(UUID raidId, int confirmedCount) { ... }
    static RaidEvent deleted(UUID raidId) { ... }
}
```

- Las factorías estáticas se conservan: call sites de `RaidService` y tests no cambian.
- `type()` y `data()` siguen en la interfaz: `RaidEventStreamRegistry.broadcast` no
  necesita ni un solo cambio (sigue haciendo `.name(event.type()).data(event.data())`).
- **Formato en el cable intacto**: `Created.data()` devuelve el `RaidResponse` (igual
  que hoy); `AttendanceChanged.data()` y `Deleted.data()` devuelven `this`, y Jackson
  serializa los componentes del record (`raidId`, `confirmedCount` / `raidId`) — JSON
  idéntico a los actuales `AttendancePayload`/`DeletedPayload`, porque `type()` no es
  componente del record y por tanto no se serializa. El frontend no se entera.
- Tests a actualizar: `RaidEventStreamRegistryTest` (compara `data()` contra los
  payloads viejos) y `RaidServiceTest` (ídem).
- *Alternativas descartadas*: (a) dejar `record(String, Object)` — tag y payload sin
  tipo, exactamente lo que sealed viene a eliminar; (b) pattern matching exhaustivo en
  el registry — innecesario, los accessores de la interfaz bastan y el registry no
  ramifica por tipo; (c) sellar la jerarquía de excepciones — evaluada y descartada:
  las excepciones cruzan features (gym/pokemon/raid) y `GlobalExceptionHandler` las
  agrupa por status; una jerarquía sealed acoplaría features y no aporta exhaustividad
  útil.
- Tras evaluar el resto del código, `RaidEvent` es el único candidato natural: el
  resto de tipos o son value objects abiertos (`GpsCoordinates`, responses) o ya son
  records finales de a un caso.

### D5. Eliminar `spring-data-commons` del pom

Se quita la declaración; `Page`, `Pageable`, `PageableExecutionUtils` y `Specification`
siguen resolviendo vía `spring-boot-starter-data-jpa` (misma versión gestionada por el
BOM). *Alternativa descartada*: conservarla con comentario "declare what you import
directly" — el resto del pom sigue la convención de starters y una excepción sin
justificación es ruido.

## Risks / Trade-offs

- [Integración externa aún usando GET `/logout`] → 404 en vez de logout. El único
  consumidor conocido es el header del frontend, que se actualiza en este mismo change;
  los tests de seguridad lo cubren.
- [`/logout` fuera de CSRF] → un atacante same-site podría provocar un logout.
  Aceptado explícitamente: es la misma premisa same-site ya documentada en la config
  de seguridad y en el spec de la cookie; el vector cross-site real queda bloqueado por
  `SameSite=Lax`.
- [Divergencia del formato SSE al refactorizar `RaidEvent`] → el frontend parsea
  `raidId`/`confirmedCount` del data. Mitigación: los tests actualizados aseveran sobre
  `data()`/`type()` y revisión del contrato con `RaidRealtimeService` del frontend
  (sin cambios esperados).
- [Ventana de borrado tras arranque con `initialDelay`] → una raid expirada hace más
  de 24 h puede esperar hasta la primera hora del job en vez de borrarse en el
  arranque. Impacto nil: no aparece en el listado de activas (que solo consulta raids
  activas) y el borrado es idempotente.
- [Deploy conjunto] → el contrato de logout cambia; backend y frontend deben desplegarse
  juntos (rollback: revertir ambos).

## Migration Plan

1. Backend: matcher POST-only + exclusión CSRF + quit `@PreAuthorize` + `initialDelay`
   + sealed `RaidEvent` + pom; actualizar tests.
2. Frontend: form POST en `header.component.ts`.
3. Desplegar backend y frontend juntos (mismo release). Rollback: revert de ambos.

## Open Questions

Ninguna: las decisiones de método de logout y alcance de sealed ya fueron confirmadas
por el usuario (POST-only; sealed donde sea natural → `RaidEvent` como único candidato).