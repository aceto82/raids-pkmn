# Proposal

## Why

El informe de revisión consolidado (`revisiones/2026-12-16-informe-revision-consolidado.md`, hallazgos importantes del backend 12 y 13) dejó dos deudas verificadas en el código actual:

1. **Nombres mezclados español/inglés**: la API JSON de niveles expone campos en español (`descripcion`, `icono`, `estado`) mientras el resto de la API (`gym`, `raid`, `pokemon`) está íntegramente en inglés; la feature `niveles` también rompe la convención de nombres de clases/servicios. En el frontend, el formulario usa `bossOscuro` mientras la API usa `bossDark`.
2. **Sin límite de raids por usuario ni paginación del listado**: `RaidService.create` no limita cuántas raids activas puede tener un usuario (spam posible) y `GET /api/v1/raids` devuelve todas las raids activas de una sola vez, a diferencia de los gimnasios y Pokémon que ya paginan en servidor con tope (`Pagination.MAX_PAGE_SIZE = 100`).

## What Changes

- **Unificar la feature `niveles` a inglés (la base de datos queda excluida)**:
  - Renombrar la feature y sus clases: paquete `niveles` → `level`, `Nivel` → `Level`, `NivelResponse` → `LevelResponse`, `NivelesService` → `LevelService`, `NivelesController` → `LevelController`, `NivelJpaRepository` → `LevelJpaRepository`.
  - Campos JSON en inglés: `descripcion` → `description`, `icono` → `icon`, `estado` → `status`.
  - Endpoint `/api/v1/niveles` → `/api/v1/levels` (**BREAKING**: el frontend es el único consumidor y se actualiza en el mismo change).
  - Por coherencia, los campos de raid que referencian el nivel también pasan a inglés: `nivelId` → `levelId` (cuerpo de `POST /api/v1/raids`) y `nivel` → `level` (respuesta de raid), y la excepción `UnknownNivelException` → `UnknownLevelException`.
  - **La BD no se toca**: la tabla `nivel` y sus columnas (`descripcion`, `icono`, `estado`, `orden`) siguen en español; la entidad mapea los campos inglés con `@Column(name = "...")`. Sin migración Flyway.
- **Frontend — alinear nomenclatura**:
  - Modelo `Nivel` → `Level` con campos en inglés (`description`, `icon`, `status`) y servicio `niveles.service` → `level.service` apuntando a `/api/v1/levels`.
  - Renombrar `bossOscuro` → `bossDark` en la capa de formulario (`RaidFormData`, `FormatService`, controles de `GymComponent`) para que todo el flujo sea consistente con la API.
- **Límite de raids activas por usuario (BREAKING en caso de abuso, no en el contrato normal)**: un usuario autenticado no podrá tener más de **20 raids activas** (hora establecida + 20 min posterior a `now`); al superar el límite la creación se rechaza con **409** y un mensaje descriptivo. La raid no se persiste.
- **Paginar el listado de raids activas (BREAKING)**: `GET /api/v1/raids` pasa a aceptar `page`/`size` (con el tope compartido `Pagination.MAX_PAGE_SIZE = 100`) y a devolver una respuesta paginada con el mismo shape plano que ya usan gimnasios y Pokémon. El frontend `/raids` se adapta con paginación en servidor.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: el requisito "Listar raids activas" cambia a listado paginado en servidor; se añade el requisito del límite de 20 raids activas por usuario con rechazo 409.
- `niveles-service`: el requisito "Listar niveles de incursión activos" cambia los nombres de los campos expuestos en la API a inglés (la persistencia y el seed siguen igual).
- `frontend`: la pantalla de raids convocadas pasa a listar con paginación en servidor; el modelo de nivel y el formulario de la raid adoptan la nomenclatura en inglés.

## Impact

- **Backend**:
  - Feature `niveles` renombrada a `level` (entity, repository, service, web, response) y campos JSON en inglés; `RaidService`/`RaidResponse` referencian `Level`.
  - `RaidController`/`RaidService`: paginación del listado (reutilizando `Pagination` y el shape de página plano existente) y nuevo chequeo de límite en `create` con excepción de dominio propia (p. ej. `RaidLimitExceededException`) mapeada a 409 en `GlobalExceptionHandler`.
  - Tests existentes de `niveles` y `raid` actualizados; tests nuevos para el límite y la paginación.
- **Frontend**: `models/nivel.ts` → `models/level.ts`, `service/niveles.service.ts` → `service/level.service.ts`, `FormatService`/`RaidFormData`/`GymComponent` (`bossOscuro` → `bossDark`), `RaidsComponent` y `raids.service` adaptados a la respuesta paginada con paginador en servidor.
- **API**: cambios breaking en `/api/v1/raids` (paginación) y `/api/v1/niveles` → `/api/v1/levels` (ruta y campos). El frontend de este repo es el único consumidor conocido; no hay clientes externos.
- **Base de datos**: sin cambios (la tabla `nivel` y sus columnas se conservan; se mapean desde campos inglés).