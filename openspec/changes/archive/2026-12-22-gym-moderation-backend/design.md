# Design

## Context

Ver `proposal.md` para la motivación. Estado actual relevante:

- El feature `gym` es de solo lectura: `Gym` (JPA, sin estado ni autor), `GymReadService` y puerto `GymRepository` de solo lectura; el catálogo viene de migraciones Flyway (`V1`, `V5`). La lectura pública pasa por `GymReadService` y `GymRepositoryAdapter` (Specification + paginación); el feature `raid` consume el catálogo vía el puerto `GymDirectory`, implementado por `GymDirectoryAdapter` sobre `GymReadService`.
- Seguridad: `KeycloakSecurityConfig` hace login OIDC con sesión de servidor y `anyRequest().authenticated()`, sin converter de autoridades ni roles; `@EnableMethodSecurity` ya está activo. La identidad se obtiene con `principal.getName()` (`preferred_username`).
- Keycloak: realm export versionado en `e2e/keycloak/` (sin roles ni usuarios) y provisioning E2E en `e2e/scripts/provision-keycloak.mjs` que crea usuarios por la Admin REST.
- El límite por usuario de `RaidWriteService` (conteo por `createdBy`) es el precedente de la cuota.

## Goals / Non-Goals

**Goals:**

- Primer camino de escritura del feature `gym`, respetando la estructura hexagonal lite (`domain` / `application` / `adapter`, servicios sin DTOs web, puertos de salida propios).
- Visibilidad pública solo `ACTIVO` en todas las vías de lectura, incluida la resolución de gym al crear una raid.
- Roles de realm de Keycloak reconocidos en la sesión, con autorización por rol y una forma de que el cliente conozca sus roles.
- Cuota de 20/día por usuario en día calendario `America/Bogota`, contando todas las creaciones.

**Non-Goals:**

- UI de creación ni panel de administración (cambio frontend posterior).
- Edición o eliminación por el dueño de sus gyms pendientes.
- Detección de duplicados; restricción de unicidad en creación.
- Roles en la base de datos propia ni gestión de usuarios desde la aplicación.

## Decisions

### 1. Roles desde `realm_access` con un converter OIDC

Se añade un `OidcUserAuthoritiesConverter` que lee `realm_access.roles` del ID token y los mapea a `ROLE_ADMIN` / `ROLE_USER` (prefijo `ROLE_`), registrándolo como `userAuthoritiesConverter` en `oauth2Login`. La autorización se hace con `@PreAuthorize("hasRole('ADMIN')")` en los endpoints de administración; sin rol, Spring Security devuelve 403. Se prefieren realm roles sobre client roles porque el rol es de la persona, no del cliente, y el realm export ya es la fuente de verdad. Alternativa descartada: tabla local de roles, que desincronizaría de Keycloak.

### 2. Identidad del cliente vía `GET /api/v1/me`

Un endpoint nuevo en el paquete `security` devuelve el `preferred_username` y los roles de la sesión actual (derivables de las authorities). La SPA no puede leer los claims del ID token por estar autenticada con cookie de sesión, así que este endpoint es el único canal fiable para mostrar/ocultar acciones de administración. Alternativa descartada: exponer el ID token al frontend, que rompe el modelo de sesión endurecido actual.

### 3. Modelo de dominio: estado en el agregado, reglas en el dominio

`Gym` gana `GymStatus` (`PENDIENTE`, `ACTIVO`, `INACTIVO`, persistido como `VARCHAR`), `createdBy` (nullable: los sembrados no tienen autor) y `createdAt`. Las transiciones y la edición de campos se expresan como métodos del agregado; la cuota y la visibilidad se deciden en la aplicación. La migración `V6` añade las columnas y hace backfill de los gyms existentes a `ACTIVO`, de modo que el catálogo actual no desaparezca. No se impone unicidad sobre nombre/coordenadas: la revisión del administrador decide duplicados.

### 4. Escritura separada de lectura, con comandos propios

Se crea `GymWriteService` (análogo a `RaidWriteService`/`RaidReadService`) que recibe comandos de aplicación (`CreateGymCommand`, `UpdateGymCommand`, `ChangeGymStatusCommand`) y devuelve vistas propias; el controller mapea el `@RequestBody` validado a comando y usa `principal.getName()` como autor. El puerto de salida se amplía con `save`, `findByIdForAdmin`, `findByCreatedBy`, `findAllByStatus` y `countByCreatedByAndCreatedAtBetween`. La cuota se evalúa contando creaciones en el intervalo `[inicio, fin)` del día calendario `America/Bogota` (resuelto con `ZoneId` y `LocalDate` en el servicio) y se responde 429 al excederla. El chequeo es check-then-act sin bloqueo: bajo concurrencia extrema podría admitirse una creación extra; se acepta por ser una cuota blanda de abuso, no una invariante de integridad (ver Riesgos).

### 5. Visibilidad: el filtro vive en lectura y en `GymDirectory`

`GymReadService` filtra por `ACTIVO` en listado, detalle, ciudades y cercanía; el detalle público devuelve 404 para `PENDIENTE`/`INACTIVO` (sin filtrar por autor para no revelar existencia). Se añaden vías separadas para "mis gyms" (por `createdBy`) y para el administrador (por estado / por id sin restricción). `GymDirectoryAdapter` no cambia de firma: al delegar en `GymReadService`, hereda el filtro, así que crear una raid sobre un gym no activo se rechaza igual que sobre uno inexistente.

### 6. Endpoints de administración

`PUT /api/v1/gyms/{id}/status` (cuerpo: estado destino) y `PUT /api/v1/gyms/{id}` (cuerpo: campos editables), ambos con `@PreAuthorize("hasRole('ADMIN')")`. Se mantienen bajo `/api/**`, ya exentos de CSRF por la decisión documentada en `KeycloakSecurityConfig`; al exigir cuerpo JSON, un formulario cross-origin simple no puede invocarlos (preflight bloqueado por CORS). La creación usa `POST /api/v1/gyms`; "mis gyms" usa `GET /api/v1/gyms/mine` (ruta antes que `/{id}` para no colisionar con el UUID).

### 7. Roles en el realm y provisioning

El realm export define `realmRoles` `admin` y `user`; el script de provisioning crea los roles si no existen (idempotente) y asigna `admin` únicamente a un usuario de pruebas dedicado, configurado por variables de entorno, sin registrar credenciales en los artifacts. Los usuarios E2E actuales quedan como usuarios comunes.

## Risks / Trade-offs

- [Cuota no atómica] → El conteo + inserción puede admitir una creación extra bajo peticiones simultáneas del mismo usuario. Mitigación: se acepta como cuota blanda; si se endurece, la vía sería un conteo en la misma transacción con bloqueo o una tabla de cupo diario.
- [Filtrar en lectura con Specification] → Añadir `status = ACTIVO` a cada consulta debe hacerse de forma uniforme; un olvido dejaría visibles gyms pendientes. Mitigación: el filtro se centraliza en el adapter/servicio de lectura y se cubre con tests de cada vía (listado, detalle, ciudades, cercanía, `GymDirectory`).
- [Backfill incorrecto] → Si la migración no marca los sembrados como `ACTIVO`, el catálogo desaparece al desplegar. Mitigación: la migración hace el backfill en el mismo script y un test de integración verifica la visibilidad del catálogo precargado.
- [Converter de roles] → Un claim mal formado o ausente no debe romper el login. Mitigación: el converter tolera ausencia de `realm_access` y trata al usuario como común; se cubre con tests de la configuración de seguridad.

## Migration Plan

1. Desplegar backend con la migración `V6` (aditiva: columnas nuevas + backfill); sin downtime de datos, reversible desactivando la escritura (las lecturas siguen sirviendo el catálogo).
2. Levantar Keycloak con el realm export actualizado (roles definidos) y ejecutar el provisioning, que asigna `admin` al usuario dedicado de pruebas.
3. Verificar: catálogo precargado visible, creación de gym en `PENDIENTE`, aprobación por `admin` y rechazo de moderación sin rol. El cambio frontend se despliega después, sin dependencia de datos.

## Open Questions

- Ninguna bloqueante: la ventana de cuota, el alcance de edición del admin y la visibilidad del dueño quedaron decididos en la exploración. La forma exacta del cuerpo de `PUT /status` (enum vs. verbo por estado) se fija en la implementación sin cambiar los specs.
