# Design

## Context

Ver `proposal.md` para la motivación. Estado actual relevante: `RaidController` no tiene `GET /{id}`; `KeycloakSecurityConfig` autentica todo salvo health/docs; `RaidReadService` solo lista (con `Principal`); la SPA es cliente puro (`index.html` estático, sin SSR); `RaidCardComponent` ya oculta eliminar si `canDelete=false` y copia sin sesión; el mapa vive en un modal sobre `buildOsmEmbedUrl`; `AppComponent` inyecta `RaidRealtimeService` globalmente y un 401 del stream redirige a login.

## Goals / Non-Goals

**Goals:**

- Detalle público por id sin sesión, con indicadores de usuario en falso.
- URL compartible `/r/{id}` con OpenGraph real (HTML servido por el backend).
- Vista pública reutilizando la card, con mapa inline debajo.
- Botón Compartir junto a copiar en la card.

**Non-Goals:**

- Listado público de raids, edición ni confirmación desde la vista pública.
- SSR de la SPA ni caché de metadatos; la vista pública es un snapshot de la raid.
- Ocultar el header/navbar en la vista pública: solo no se enlaza la ruta.

## Decisions

### 1. Lectura pública por id en el dominio de aplicación

`RaidReadService.getById(UUID)` devuelve `Optional<RaidDetailView>` reutilizando el puerto `RaidRepository.findById` y los directorios de gimnasio/nivel/pokémon, con `confirmedByMe=false`, `canDelete=false` y `distanceKm=null`. El controller `GET /{id}` no recibe `Principal` y lanza `RaidNotFoundException` (404 existente) si la raid no existe o `!isActive(now)`. Alternativa descartada: filtrar el listado por id, que expondría semántica de paginación y dependería del usuario.

### 2. Matchers públicos acotados a UUID

`permitAll` solo para `GET /api/v1/raids/{id:uuid}` y `GET /r/{id:uuid}` (regex de UUID en el patrón). Un matcher genérico `/api/v1/raids/*` también capturaría `/api/v1/raids/stream` y haría público el SSE. Un id no-UUID en la ruta pública responde 404, no 400.

### 3. Página OpenGraph servida por el backend

Nuevo adaptador web `RaidSharePageController` (`GET /r/{id}`, `text/html`) que resuelve la raid con el mismo caso de uso público y genera un HTML mínimo con `og:title`, `og:description`, `og:image` (sprite shiny si `bossShiny`, si no `front_default`; sin sprite, se omite `og:image`) y `og:url`, más un `<meta http-equiv="refresh">` a la vista de la SPA. Alternativa descartada: setear metadatos con Angular `Meta`, porque los crawlers no ejecutan JS; y SSR completo, por el costo de introducir un servidor Node solo para esto.

### 4. Ruta y modo público en la SPA

Ruta lazy `raids/:id` en `raids.routes.ts` sin guard ni entrada en el header. `PublicRaidDetailComponent` lee el id de la ruta y carga con `httpResource` vía `RaidsService.getRaidRequest(id)`; 404 muestra estado de no encontrada. `RaidCardComponent` gana un input `publicMode` (por defecto `false`) que oculta confirmar y el botón de mapa (el mapa ya está debajo); copiar y compartir quedan visibles.

### 5. Mapa inline reutilizable

Se extrae `GymMapEmbedComponent` (inputs de coordenadas, sanitiza `buildOsmEmbedUrl`) usado por la vista pública y por el modal existente, en vez de duplicar el iframe.

### 6. Botón Compartir

`share()` en la card construye `${environment.backendUrl}/r/${raid.id}`: usa `navigator.share` si está disponible y copia la URL al portapapeles (con snackbar) como alternativa. No requiere sesión ni backend nuevo.

### 7. SSE sin redirección en la vista pública

`RaidRealtimeService` no conecta mientras la ruta actual es el detalle público (`/raids/:id`) y reconecta al salir de ella (escuchando navegación). Así un visitante anónimo no recibe el 401 → login del probe de sesión; los usuarios autenticados en el listado conservan el comportamiento actual.

## Risks / Trade-offs

- [El sprite de `og:image` apunta a un host externo] → Los crawlers lo obtienen directamente; si no hay sprite, se omite `og:image` en vez de inventar una imagen.
- [`createdBy` viaja en el JSON público] → Reutiliza el DTO del listado; el nombre de usuario ya es visible para cualquier autenticado y la UI pública no lo muestra. Si se quiere ocultarlo, basta un assembler público que lo deje en `null`.
- [La vista pública es un snapshot] → No hay resync en vivo; aceptable para compartir, el conteo puede quedar desactualizado unos segundos.

## Migration Plan

Cambio aditivo sin migraciones ni cambios de modelo: se despliega backend y frontend juntos. Rollback: retirar la ruta, el matcher público y los componentes nuevos; nada existente depende de ellos.
