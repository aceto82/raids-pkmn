# Proposal

## Why

El informe de revisión consolidado (16-dic-2026) dejó seis hallazgos menores en el
backend; tras revisarlos contra el código actual, cinco siguen vigentes y son de
bajo coste pero acumulan ruido o riesgos reales: anotaciones de seguridad redundantes
que duplican la fuente de verdad de autorización, un endpoint de logout accesible por
GET (vector de logout forzado y fricción con el flujo de single sign-out), un job de
limpieza que se ejecuta inmediatamente en cada arranque, tipos Java 21 infrautilizados
donde un conjunto cerrado de eventos se beneficia de sealed, y una dependencia explícita
redundante en el pom. Arreglarlos ahora, mientras el contexto está fresco, evita que se
propaguen.

## What Changes

- **Eliminar `@PreAuthorize("isAuthenticated()")` de los 4 controllers** (9
  anotaciones: `GymController`×2, `PokemonController`×2, `RaidController`×6,
  `LevelController`×1). La filter chain ya aplica `anyRequest().authenticated()` y no
  hay endpoints públicos; la autorización queda con una única fuente de verdad.
  Comportamiento observable idéntico.
- **BREAKING (contrato de API): restringir el logout a POST.** El
  `logoutRequestMatcher` de `KeycloakSecurityConfig` acepta actualmente GET y POST; se
  deja solo POST para eliminar el logout forzado por navegación GET (p. ej. un enlace
  malicioso). GET `/logout` deja de procesarse como logout. El frontend (`header`) pasa
  de `window.location.href` a enviar un formulario POST oculto, preservando la
  navegación de primer nivel que sostiene el single sign-out (302 al
  `end_session_endpoint` de Keycloak y retorno vía `post_logout_redirect_uri`). Se
  excluye `/logout` de la protección CSRF con la misma premisa same-site ya documentada
  para `/api/**` (`SameSite=Lax` impide que un formulario cross-site lleve la cookie de
  sesión). Los tests de `KeycloakSecurityConfigTest` que ejercen GET `/logout` pasan a
  POST.
- **Añadir `initialDelay` a `RaidCleanupJob`**: la limpieza de retención deja de
  ejecutarse inmediatamente en cada arranque y pasa a la primera hora tras él.
- **Aplicar sealed interfaces donde sea natural**: `RaidEvent` pasa de
  `record(String type, Object data)` a una `sealed interface` con tres variantes
  (`Created`, `AttendanceChanged`, `Deleted`), conservando las factorías estáticas y el
  formato JSON sobre el cable (sin cambios para el frontend). Se evalúa el resto del
  código y se documenta por qué no hay otros candidatos naturales.
- **Eliminar `spring-data-commons` explícito del `pom.xml`**: ya llega transitivamente
  con `spring-boot-starter-data-jpa` y todos los imports reales
  (`Page`, `Pageable`, `PageableExecutionUtils`, `Specification`) están cubiertos.

Queda explícitamente **fuera de alcance** el hallazgo sobre `equals`/`hashCode` de
`Gym` y `Raid`: se deja como está (riesgo bajo, no se usan como claves, y el
`equals`/`hashCode` de `RaidConfirmationId` es obligatorio por ser PK compuesta, no una
convención incumplida).

## Capabilities

### New Capabilities

(Ninguna.)

### Modified Capabilities

- `backend-api-security`: el requisito "User session termination" cambia — el endpoint
  de logout pasa a aceptar únicamente POST; las peticiones GET ya no lo procesan como
  logout. El resto del requisito (invalidación de sesión y coordinación de single
  sign-out con Keycloak) se mantiene.

Los demás puntos (quitar `@PreAuthorize`, `initialDelay` del job, sealed en `RaidEvent`,
limpieza del pom) son refactor internos sin cambio de comportamiento observable: no
modifican requisitos de ninguna capability.

## Impact

- **Backend**: `security/KeycloakSecurityConfig.java` (matcher de logout, CSRF),
  `gym/web/GymController.java`, `pokemon/web/PokemonController.java`,
  `raid/web/RaidController.java`, `level/web/LevelController.java`,
  `raid/service/RaidCleanupJob.java`, `raid/service/RaidEvent.java`,
  `raid/service/RaidEventStreamRegistry.java` (solo si el dispatch de `data()` lo
  requiere), `pom.xml`, `KeycloakSecurityConfigTest`, `RaidEventStreamRegistryTest`,
  `RaidServiceTest`.
- **Frontend**: `header.component.ts` (cambio de `window.location.href` a form POST
  hacia el logout del backend). No cambia la UI ni el comportamiento percibido.
- **APIs**: contrato de `/logout` más estricto (POST únicamente); ningún otro endpoint
  cambia. El formato de los eventos SSE no cambia.
- **Sin cambios de base de datos ni de configuración de Keycloak.**