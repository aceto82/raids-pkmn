# Design

## Context

Ver `proposal.md` para la motivación. Estado actual relevante:

- `GET /api/v1/gyms` ya filtra por `city` (coincidencia exacta) y `search` vía
  `GymReadService` → `GymRepository` → `GymRepositoryAdapter` (Specification JPA); el
  frontend `GymsService.listGymsRequest` ya envía `city`, pero `GymsComponent` no lo
  cablea en su estado de consulta.
- `GET /api/v1/raids` pagina raids activas (`raidTime > now - 20min`) en
  `RaidJpaRepository.findByRaidTimeAfter`. La entidad `Raid` solo guarda `gymId`; la
  ciudad vive en `gym` y se resuelve perezosamente vía el puerto `GymDirectory`
  (patrón puerto-en-el-consumidor: `GymDirectoryAdapter` delega en `GymReadService`).
- El seed Flyway tiene una sola ciudad (`Barrancabermeja`, 87 gyms), por lo que el
  catálogo nacerá trivial, pero el diseño debe soportar varias ciudades sin cambios.
- La autenticación Keycloak cubre `/api/**` globalmente; no se toca seguridad.

## Goals / Non-Goals

**Goals:**

- Catálogo de ciudades derivable del propio catálogo de gyms, sin tabla ni migración
  nueva, y reutilizable por ambas pantallas.
- Filtro de raids por ciudad con paginación correcta (filtrar antes de paginar).
- Selectores consistentes en ambas pantallas, con reinicio de paginación al cambiar.

**Non-Goals:**

- No se denormaliza `city` en la raid ni se crean entidades de ciudad.
- No se añade conteo de gyms/raids por ciudad ni búsqueda por ciudad en el endpoint de
  ciudades (solo nombres distintos, ordenados — decisión confirmada en exploración).
- No se cambia el modelo de gimnasio ni el seed; no se tocan los eventos SSE más allá
  de respetar el filtro activo en el cliente.

## Decisions

### 1. Endpoint `GET /api/v1/gyms/cities` dentro del feature `gym`

- **Decisión**: subrecurso de `gyms`, con handler propio en `GymController`
  (`@GetMapping("/cities")`), caso de uso `GymReadService.listCities()` y método
  `GymRepository.findCities()` implementado con
  `SELECT DISTINCT g.city FROM Gym g ORDER BY g.city ASC` en `GymJpaRepository` /
  `GymRepositoryAdapter`. La respuesta es un arreglo JSON de strings.
- **Alternativa descartada**: recurso independiente `GET /api/v1/cities` — el dato vive
  en la tabla `gym` y no tiene dueño propio; crearía una superficie sin feature.
- **Alternativa descartada**: derivar ciudades en el cliente desde la primera página de
  gyms — incompleto por la paginación en servidor.
- El segmento literal `cities` gana sobre `{id}` (UUID tipado) en el matching de Spring
  MVC; no se requiere reordenar handlers.

### 2. Filtro de raids en servidor vía `GymDirectory.findIdsByCity`

- **Decisión**: `RaidController.listActive` acepta `city` opcional y lo pasa a
  `RaidReadService.listActive(username, city, page, size)`. El servicio resuelve los
  ids de gimnasio de la ciudad con un nuevo método `GymDirectory.findIdsByCity(city)`
  (implementado por `GymDirectoryAdapter` delegando en `GymReadService` →
  `GymRepository.findIdsByCity`, query `SELECT id FROM Gym WHERE city = ?`) y consulta
  `RaidRepository.findByRaidTimeAfterAndGymIdIn(cutoff, gymIds, page, size)`: una query
  paginada nueva en `RaidJpaRepository` que filtra por `raidTime` y `gymId IN (...)`.
  Si la ciudad no tiene gimnasios, el servicio devuelve una página vacía sin consultar
  raids (corta el atajo de `IN ()`).
- **Alternativa descartada**: filtrar en el cliente con `gym.city` ya presente en cada
  `RaidResponse` — filtra solo la página actual y corrompe los metadatos de paginación.
- **Alternativa descartada**: denormalizar `city` en `Raid` — duplica un dato del
  catálogo, exige migración y puede quedar desactualizado.
- La coincidencia de ciudad es exacta (igual que en `GET /api/v1/gyms?city=`); no se
  introduce normalización case-insensitive en este cambio.

### 3. Frontend: un recurso de ciudades compartido, selectores en ambas pantallas

- **Decisión**: `GymsService` expone `listCitiesRequest()` (descriptor
  `HttpResourceRequest`) y `RaidsService` reutiliza el mismo endpoint vía un descriptor
  equivalente en su propio servicio (sin importar el servicio de otra feature en el
  componente); cada componente carga ciudades con `httpResource<string[]>` y expone un
  `mat-select` con opción vacía "Todas las ciudades". El estado de consulta de
  `GymsComponent` gana el campo `city` (junto a `search`/`page`) y el de
  `RaidsComponent` gana el campo `city` (junto a `page`); cambiar de ciudad reinicia
  `page` a 0, igual que la búsqueda de gyms. `RaidsService.listRaidsRequest` acepta
  `city?` opcional y lo añade a los `HttpParams`.
- **Alternativa descartada**: un store/servicio global de ciudades — el catálogo es
  pequeño y estable; `httpResource` por pantalla evita acoplar estado entre features.
- En `RaidsComponent`, los eventos SSE se siguen aplicando al store de lista, pero se
  descartan los payloads cuya `gym.city` no coincide con el filtro activo (o se
  revalida la lista visible); la decisión fina de dónde hacer ese descarte se fija en
  la implementación según el punto de entrada de los eventos.

## Risks / Trade-offs

- [El filtro de raids añade una query extra (`findIdsByCity`) por petición] → Mitigación:
  una sola query adicional por listado, sin join; el catálogo de gyms es pequeño y la
  ciudad se puede acotar con el índice `idx_gym_city` ya existente.
- [Un `city` con mayúsculas distintas no coincide (exacto)] → Mitigación: la UI solo
  ofrece valores devueltos por el endpoint, así que el desajuste solo afecta a clientes
  que escriban el parámetro a mano; se documenta la coincidencia exacta en la spec.
- [El handler `/cities` podría competir con `/{id}` si el tipo de la ruta cambiara] →
  Mitigación: `{id}` es `UUID`; un literal `cities` no es parseable como UUID y Spring
  prioriza el segmento literal; se cubre con un test de ruta en el controller.
- [SSE puede insertar raids de otra ciudad en la lista filtrada] → Mitigación: descarte
  por `gym.city` contra el filtro activo, cubierto por escenarios en la spec de
  frontend.

## Migration Plan

Sin migraciones de datos ni despliegue en etapas: el cambio es aditivo (endpoint nuevo,
parámetro opcional, UI nueva). Rollback = revertir el commit; no hay estado persistido
que limpiar.

## Open Questions

Ninguna que afecte a specs o tareas: el punto fino del descarte de eventos SSE en el
cliente se resuelve durante la implementación sin cambiar el comportamiento especificado.
