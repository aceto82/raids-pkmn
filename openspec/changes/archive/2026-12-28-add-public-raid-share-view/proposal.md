# Proposal

## Why

Hoy una raid solo se puede difundir copiando el texto formateado: no existe una URL pública por raid que un visitante sin sesión pueda abrir para ver la card y el mapa del gimnasio. Al compartir un enlace en WhatsApp/Discord/Telegram, además, no hay una vista previa con la imagen del jefe y los datos de la raid, porque la SPA es cliente puro y no genera metadatos OpenGraph legibles por los crawlers.

## What Changes

- **Nuevo endpoint público de detalle**: `GET /api/v1/raids/{id}` accesible sin sesión, que devuelve la raid con `confirmedByMe=false` y `canDelete=false`. Devuelve 404 si la raid no existe o ya no está activa (ventana de 20 minutos desde su hora establecida).
- **Nueva URL compartible con OpenGraph**: `GET /r/{id}` servido por el backend como HTML con metadatos `og:title`, `og:description`, `og:image` (sprite shiny si la raid lo es, si no el sprite normal) y `og:url`, que redirige a la vista de la SPA. Es la URL que se comparte, no la ruta de la SPA.
- **Nueva ruta pública en la SPA**: `raids/:id` (lazy, sin guard y sin enlace en el navbar) que carga la raid por id, reutiliza `RaidCardComponent` en modo público (sin confirmar ni eliminar; se conservan copiar y compartir) y muestra el mapa del gimnasio debajo de la card, en línea.
- **Botón Compartir en la card**: junto al botón de copiar formato, en la `RaidCard` de la raid creada (listado y vista pública), para compartir la URL `/r/{id}` (Web Share API cuando esté disponible; copia al portapapeles como alternativa).
- **Aislamiento de sesión en la vista pública**: el stream SSE global no debe redirigir a login ante un 401 cuando el visitante no tiene sesión en la ruta pública.

## Capabilities

### New Capabilities

Ninguna: el comportamiento se integra en las capabilities existentes.

### Modified Capabilities

- `raid-service`: detalle público por id y generación de la página OpenGraph `/r/{id}`.
- `frontend`: ruta pública `raids/:id`, modo público de la card, mapa inline y botón Compartir.
- `backend-api-security`: excepciones `permitAll` para el detalle público y la página de compartir (el resto de `/api/**` sigue autenticado).

## Impact

- Backend: `RaidController`/`RaidReadService` (nuevo caso de uso de lectura por id), `KeycloakSecurityConfig` (matchers públicos acotados), nuevo adaptador web para la página HTML de compartir; sin migraciones ni cambios de modelo.
- Frontend: `raids.routes.ts`, nuevo componente de detalle público, `RaidsService` (petición por id), `RaidCardComponent` (modo público y botón Compartir), extracción de un embed de mapa reutilizable y gateo del stream SSE en la ruta pública.
- Sin dependencias nuevas; el mapa sigue usando el embed de OpenStreetMap ya existente.
