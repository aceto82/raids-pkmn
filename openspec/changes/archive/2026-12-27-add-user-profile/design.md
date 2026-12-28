# Design

## Context

Ver `proposal.md` (Why) y `specs/user-profile/spec.md` (requisitos). Estado
actual relevante:

- La autenticación es OAuth 2.0 / OIDC contra Keycloak con cookie de sesión
  (`KeycloakSecurityConfig`, `KeycloakOidcUserService`). El `Principal` de la
  sesión es un `DefaultOidcUser` cuyo *name claim* es `preferred_username`;
  `raid.created_by`, `gym.created_by` y `raid_confirmation.username` dependen de
  ese nombre visible.
- No existe ninguna tabla de usuario ni feature `user`. La siguiente migración
  Flyway disponible es **V8**.
- Las features `raid`, `gym`, `level` y `pokemon` siguen hexagonal-lite
  (AGENTS.md): `domain/` (el agregado JPA es el agregado, reglas en el dominio),
  `application/` (servicios, commands, puertos de salida que devuelven vistas
  propias), `adapter/` (web y persistencia; los únicos que conocen Spring Data,
  JPA y DTOs web).
- Todos los endpoints `/api/**` ya exigen autenticación y el CSRF ya ignora el
  patrón de API; no hace falta tocar `KeycloakSecurityConfig`.

## Goals / Non-Goals

**Goals:**

- Perfil opcional 1:1 con la cuenta de Keycloak, asociado al `sub` inmutable.
- Lectura y actualización por el propio usuario autenticado, sin exponer
  perfiles ajenos ni aceptar identificadores de usuario en la petición.
- Seguir el patrón hexagonal-lite de las features existentes, reutilizando
  validación en el borde web y reglas en el dominio.

**Non-Goals:**

- Frontend (UI de perfil, prellenado de formularios): cambio posterior.
- Crear el perfil en el login o sincronizar con la Admin API de Keycloak.
- Exponer el perfil de otros usuarios o integrarlo en las respuestas de raids
  y gimnasios.
- Añadir campos nuevos (nombre, avatar, etc.) más allá de ciudad y equipo.

## Decisions

### 1. La clave es el `sub`, extraído solo en la feature `user`

El controller inyecta la `Authentication` de la sesión y desempaqueta el `sub`
con `authentication.getPrincipal() instanceof OidcUser` → `getSubject()`, pasando la
cadena al servicio. El desempaquetado va sobre `getPrincipal()`, no sobre la
`Authentication`: `OidcUser` no implementa `java.security.Principal` y el
`Principal` que resuelve MVC es la propia `Authentication`. Si la sesión no expone
un `sub`, el controller lanza `IllegalStateException` (→ 500).
`KeycloakOidcUserService`
**no se toca**: cambiar el *name claim* a `sub` rompería `created_by`,
confirmaciones y `GET /api/v1/me`, que dependen de `preferred_username`.

Alternativas descartadas: clave por `preferred_username` (mutable; el perfil
quedaría huérfano al cambiar el username) y guardar además el username como
dato denormalizado (riesgo de desincronización sin beneficio en este alcance).

### 2. Estructura de paquetes (hexagonal-lite)

```
com.raids.pkmn.user
  domain/        UserProfile (agregado JPA), Team (enum), exception/InvalidUserProfileException
  application/   UserProfileService, UpdateUserProfileCommand, UserProfileView,
                 port/out/UserProfileRepository
  adapter/in/web/  UserProfileController, UserProfileUpdateRequest,
                   UserProfileResponse, UserProfileResponseAssembler
  adapter/out/persistence/  UserProfileJpaRepository, UserProfileRepositoryAdapter
```

Un solo `UserProfileService` (lectura + escritura): la feature tiene un único
agregado y dos operaciones; separar en servicios de lectura/escritura no aporta
aquí (a diferencia de `raid`/`gym`, con consultas y jobs propios).

### 3. Modelo de datos

- Tabla `user_profile` (V8): `keycloak_subject VARCHAR(255) PRIMARY KEY`,
  `preferred_city VARCHAR(100) NULL`, `team VARCHAR(10) NULL`,
  `updated_at TIMESTAMPTZ NOT NULL DEFAULT now()`.
- La clave primaria es el propio `sub`: relación 1:1 con la cuenta, upsert por
  `findById(subject)`, sin columna sustituta ni FK (Keycloak es externo).
- `UserProfile` es la entidad JPA y el agregado: `update(city, team)` valida en
  el dominio (ciudad no vacía si está presente, longitud ≤ 100) y lanza
  `InvalidUserProfileException` (→ HTTP 400 vía `GlobalExceptionHandler`, igual
  que las excepciones de dominio de `raid`/`gym`). `updated_at` se actualiza con
  el `Clock` compartido (`ClockConfig`).

### 4. Equipo como enum de dominio con valores JSON en minúsculas

`Team { RED, YELLOW, BLUE }`, persistido como `STRING` y expuesto en JSON como
`"red" | "yellow" | "blue"` (misma convención que `gym_color` de `raid`).
`white` queda excluido: es un color de gimnasio, no de cuenta. Un valor
distinto produce HTTP 400 en el borde web (validación Bean Validation sobre el
request DTO, como en el resto de la API).

### 5. PATCH con reemplazo completo de los dos campos

`PATCH /api/v1/users/me` establece ciudad y equipo con los valores enviados;
campo omitido o `null` = sin definir. Se evita así la ambigüedad
ausente-vs-nulo (que exigiría tracking de presencia en el DTO) y el cliente
siempre envía el perfil completo. La escritura es upsert perezoso:
`findById(subject)` → actualizar el agregado o crear uno nuevo, dentro de una
transacción del servicio. `GET` nunca persiste: sin registro, devuelve la vista
vacía (campos nulos) con HTTP 200.

### 6. Seguridad sin cambios de configuración

Los endpoints viven bajo `/api/**` (autenticados por la regla vigente) y la
identidad sale solo de la sesión: el request DTO no acepta ningún identificador
de usuario. Sin endpoints por id de usuario no hay superficie de IDOR.

## Risks / Trade-offs

- [El desempaquetado del principal OIDC falla si cambia el mecanismo de autenticación]
  → Mitigación: es el único punto de acoplamiento con OIDC; un test web con un
  `OidcUser` simulado lo cubre. Si el login deja de ser OIDC, este es el único
  sitio a adaptar.
- [PATCH de reemplazo completo sorprende a un cliente que solo quiere cambiar
  un campo] → Mitigación: documentado en la spec; el perfil tiene solo dos
  campos y el cliente envía ambos. Si surge un tercer campo, reevaluar PATCH
  parcial con tracking de presencia.
- [Un valor de enum inválido llega como error de deserialización de Jackson en
  lugar de validación] → Mitigación: verificar en implementación que
  `GlobalExceptionHandler` lo traduce a 400; si no, mapear el equipo como
  `String` con `@Pattern` en el DTO y convertir a enum en el controller.
- [Ciudad como texto libre sin normalización] → Mitigación: misma convención
  que `gym.city`; se acepta que "Bucaramanga" y "buca­ramanga" sean distintos.
  Un catálogo de ciudades es un cambio posterior si se necesita filtrar por
  ella.

## Migration Plan

1. Desplegar con la migración `V8__create_user_profile.sql`: Flyway la aplica
   al arranque; no requiere backfill (los perfiles nacen perezosamente en el
   primer `PATCH`).
2. Rollback: `DROP TABLE user_profile` (la tabla es aditiva; ninguna otra
   tabla depende de ella). La feature puede revertirse sin tocar datos
   existentes.

## Open Questions

- ¿Conviene exponer ciudad y equipo también en `GET /api/v1/me` para el
  frontend? Se decide cuando exista la UI de perfil; no afecta a esta API.
