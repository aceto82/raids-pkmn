# Design

## Context

Ver `proposal.md` (motivo y alcance). Estado actual relevante:

- `GET /api/v1/gyms/mine` devuelve `List<GymResponse>` sin paginación ni filtros; el puerto `GymRepository.findByCreatedBy(String)` devuelve `List<Gym>` y el adaptador delega en `GymJpaRepository.findByCreatedBy`.
- `GET /api/v1/gyms/admin` ya es la referencia: `searchAdmin(status, city, search, page, size)` con `Specification` en `GymRepositoryAdapter` (ciudad exacta, `LIKE` insensible a mayúsculas sobre nombre/dirección con escape de comodines vía `likePattern`), `PageRequest` con orden `createdAt` DESC + `id` ASC y `GymPageResponse`. Existe además `/admin/cities` con ciudades de todos los estados.
- En el frontend, `AdminGymsComponent` y `GymsComponent` duplican el andamiaje de listado: señal de consulta, `Subject` + `debounceTime(300)` para el buscador, reseteo a página 0 en cada cambio de filtro y construcción de la petición en un `computed`. `MyGymsComponent` hoy es una sola llamada `httpResource<Gym[]>`.
- Ya compartido y reutilizable: `PagerComponent`, `ListStateComponent`, `deriveCities` (`@core/http/cities-resource`), `PAGE_SIZE` y `buildListParams` (`@core/http/list-params`) y el tipo `GymPageResponse`.
- Restricciones del repo: backend hexagonal lite (la aplicación no conoce Spring Data/JPA ni tipos web; los puertos viven en `application/port/out/`); frontend zoneless, standalone, `OnPush`, signals y `httpResource`; los efectos `effect()` solo como excepción documentada.

## Goals / Non-Goals

**Goals:**

- `GET /mine` paginado y filtrable (`search`, `city`) con orden estable, en paridad de contrato y validación con `/admin` y el listado público.
- `GET /mine/cities` con las ciudades propias del usuario autenticado.
- `MyGymsComponent` con buscador (debounce), selector de ciudad y `PagerComponent`, reutilizando lo compartido.
- Extraer el andamiaje de consulta de listados de gimnasios a un helper de señales adoptado por `AdminGymsComponent` y `MyGymsComponent`, eliminando la tercera copia del patrón.

**Non-Goals:**

- Filtro por estado en Mis gyms (el estado sigue mostrándose por tarjeta).
- Refactorizar `GymsComponent` (store de restore y filtro `nearby`) ni `RaidsComponent` (store propio): el helper no debe forzar esas estructuras.
- Cambios de seguridad, cuota de creación, orden por defecto distinto ni nuevos campos en `GymResponse`.

## Decisions

### D1. Filtros y paginación en servidor, no en cliente

`/mine` pasa a devolver `GymPageResponse` (breaking, solo lo consume el frontend). Filtrar en cliente exigiría seguir cargando todos los gimnasios del usuario y rompería la paginación real; además contradice el patrón ya aplicado en `/admin` y en el listado público. Alternativa descartada: mantener `List<GymResponse>` y paginar/filtrar en el componente.

### D2. Nuevo método de puerto `searchMyGyms` en lugar de reutilizar `searchAdmin`

El puerto `GymRepository` gana `Page<Gym> searchMyGyms(String createdBy, String city, String search, int page, int size)` y `List<String> findCitiesByCreatedBy(String createdBy)`. Reutilizar `searchAdmin` obligaría a filtrar por dueño en la capa de aplicación o a mezclar responsabilidades; un método propio mantiene la dirección de dependencias y deja el predicado `createdBy` dentro de la `Specification` del adaptador. `findByCreatedBy` (lista completa) se elimina: ya no tiene consumidores tras el cambio.

### D3. `Specification` propia con predicado `createdBy`, reutilizando `likePattern`

En `GymRepositoryAdapter` se añade `mySpecification(createdBy, city, search)`: igualdad en `createdBy`, ciudad exacta y búsqueda `OR` sobre `lower(name)`/`lower(address)` con el mismo `likePattern` (escape de `%`, `_` y `\`) que ya usa `adminSpecification`. No se generaliza una única `Specification` parametrizada por flags: las tres variantes difieren en predicados obligatorios (status, `createdBy`) y en el orden, y fusionarlas haría el código más frágil que repetir el patrón de predicados condicionales. El `PageRequest` usa el mismo orden que admin: `createdAt` DESC, desempate `id` ASC.

### D4. `GET /mine/cities` dedicado

La consulta `select distinct g.city from Gym g where g.createdBy = :createdBy order by g.city asc` no puede derivarse de `/cities` (solo `ACTIVO`) ni de `/admin/cities` (todos los usuarios, rol admin). El endpoint queda en el mismo `GymController`, junto a `/mine`, y resuelve el `Principal` igual que el listado. No requiere `@PreAuthorize`: la autenticación global ya rechaza a los anónimos con 401.

### D5. Validación de paginación compartida con el resto de listados

El controlador declara `page` con `@Min(0)` y `size` con `@Min(1)` (defaults `0`/`DEFAULT_PAGE_SIZE`), recorta `size` a `Pagination.MAX_PAGE_SIZE` y delega en `GymReadService.searchMyGyms(...)` que devuelve `Page<GymView>`, ensamblado con el `GymResponseAssembler` existente. Mismo comportamiento 400 que `/admin`.

### D6. Helper compartido de consulta de listados de gimnasios

Se crea un helper de señales en `features/gyms/` (p. ej. `gym-list-query.ts`) que encapsule: la señal de consulta, el `Subject` con `debounceTime(300)` + `distinctUntilChanged` ligado a `DestroyRef`, `applyFilters` con reseteo a página 0 y la señal `page` sincronizada para el paginador. Las vistas declaran su tipo de consulta (admin: `status`/`city`/`search`/`page`; mis gyms: `city`/`search`/`page`) y construyen la petición en un `computed` que el helper expone. Se adopta en `AdminGymsComponent` y `MyGymsComponent`; `GymsComponent` no se migra (su `query` es `null`-able por el restore del store y añade `nearby`).

Alternativas descartadas: una clase base (rompe la composición de componentes standalone y dificulta los tests), un componente de filtros compartido (los templates difieren: admin tiene selector de estado y acciones; el público tiene cercanía y mapa), y copiar el patrón de admin una tercera vez (deja la duplicación intacta).

### D7. Frontend: `MyGymsComponent` como espejo de admin, sin `effect()`

`GymsService.myGymsRequest(page, size, filters)` construye la petición con `buildListParams` (sin `nearby`) y `myCitiesRequest()` apunta a `/mine/cities`. El componente usa `httpResource<GymPageResponse>` sobre el `computed` de petición del helper, `deriveCities` para el selector y `PagerComponent` con `PAGE_SIZE`. El estado vacío distingue «sin gimnasios» de «sin resultados para los filtros» (mensaje sensible a `search`/`city`, como en admin). Todo el estado derivado es `computed`; no se introduce `effect()`.

## Risks / Trade-offs

- **Cambio breaking de `/mine`** → Solo lo consume `MyGymsComponent` (y sus tests); la migración es atómica dentro del cambio. El `gyms.service.spec.ts` y `my-gyms.component.spec.ts` se actualizan en la misma tarea.
- **Helper compartido mal dimensionado** → Si el tipo genérico de consulta no cubre admin y mis gyms sin condicionales, el helper se vuelve peor que la duplicación. Mitigación: extraer solo el ciclo query/debounce/página; la petición y el `emptyMessage` quedan en cada componente.
- **Orden por `createdAt` con valores nulos** (gyms precargados por migración) → El desempate por `id` ASC estabiliza la paginación incluso con `createdAt` nulo; comportamiento idéntico al ya aceptado en `/admin`.
- **Ciudades de un usuario con muchos gyms** → La consulta de ciudades distintas es barata frente a la paginación; no se introduce caché adicional.

## Migration Plan

1. Backend: puerto, adaptador, servicio y controlador (sin tocar el frontend).
2. Frontend: servicio, helper y `MyGymsComponent`; adopción del helper en `AdminGymsComponent` (sin cambio de comportamiento).
3. Verificación: tests de `GymControllerTest`/`GymRepositoryAdapter`-equivalentes, specs de `gyms.service`, `my-gyms` y `admin-gyms`, `pnpm lint`/`pnpm format` y build. Rollback: revertir el cambio completo (el contrato anterior de `/mine` no tiene otros consumidores).

## Open Questions

Ninguna: las decisiones que afectarían specs o tareas (server-side, sin filtro por estado, helper solo Admin/MyGyms) quedaron confirmadas en la exploración.
