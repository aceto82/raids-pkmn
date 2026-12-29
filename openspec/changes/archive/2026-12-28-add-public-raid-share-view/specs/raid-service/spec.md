# Spec Delta

## ADDED Requirements

### Requirement: Detalle público de raid por id
El sistema SHALL exponer el detalle de una raid por su id sin exigir sesión, con los indicadores de usuario actual en falso: `confirmedByMe=false` y `canDelete=false`, independientemente de si el visitante está autenticado.

#### Scenario: Visitante sin sesión consulta una raid activa
- **WHEN** un cliente sin sesión consulta `GET /api/v1/raids/{id}` de una raid activa
- **THEN** el sistema responde HTTP 200 con la raid, `confirmedByMe=false` y `canDelete=false`

#### Scenario: Usuario autenticado consulta el detalle público
- **WHEN** un usuario autenticado consulta `GET /api/v1/raids/{id}` por la ruta pública
- **THEN** el sistema responde HTTP 200 con `confirmedByMe=false` y `canDelete=false`, sin reflejar su confirmación ni su rol de creador

### Requirement: El detalle público solo muestra raids activas
El sistema SHALL responder 404 al detalle público cuando la raid no existe o ya no está dentro de su ventana activa (20 minutos desde su hora establecida).

#### Scenario: Detalle de raid inexistente
- **WHEN** un cliente consulta `GET /api/v1/raids/{id}` con un id que no existe
- **THEN** el sistema responde HTTP 404

#### Scenario: Detalle de raid ya inactiva
- **WHEN** un cliente consulta `GET /api/v1/raids/{id}` de una raid cuya ventana activa ya terminó
- **THEN** el sistema responde HTTP 404

### Requirement: Página de compartir con OpenGraph
El sistema SHALL servir en `GET /r/{id}` una página HTML con metadatos OpenGraph de la raid activa: título y descripción con los datos de la raid y `og:image` con el sprite del jefe (shiny si la raid es shiny, si no el sprite normal), que redirige a la vista pública de la SPA.

#### Scenario: Página de compartir de una raid shiny
- **WHEN** un crawler o un navegador consulta `GET /r/{id}` de una raid activa con `bossShiny=true` y sprite shiny disponible
- **THEN** el sistema responde HTML con `og:image` apuntando al sprite shiny y una redirección a la vista pública de la raid

#### Scenario: Página de compartir de una raid normal
- **WHEN** un crawler o un navegador consulta `GET /r/{id}` de una raid activa sin shiny
- **THEN** el sistema responde HTML con `og:image` apuntando al sprite normal y una redirección a la vista pública de la raid

### Requirement: Página de compartir de raid inexistente o inactiva
El sistema SHALL responder 404 en `GET /r/{id}` cuando la raid no existe o ya no está activa, sin generar metadatos de una raid inexistente.

#### Scenario: Compartir una raid inexistente
- **WHEN** un cliente consulta `GET /r/{id}` con un id que no existe
- **THEN** el sistema responde HTTP 404

#### Scenario: Compartir una raid ya inactiva
- **WHEN** un cliente consulta `GET /r/{id}` de una raid cuya ventana activa ya terminó
- **THEN** el sistema responde HTTP 404
