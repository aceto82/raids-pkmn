# Design

## Context

Ver `proposal.md` para la motivación. Estado actual: `gym` usa paquetes planos y `GymService` conoce Spring Data/JPA (`Page`, `Specification`, `GymJpaRepository`); `raid` se acopla a la persistencia de `gym` a través de `GymDirectoryAdapter`. Las referencias del patrón son `pokemon` (solo lectura, puerto `PokemonCatalog`, `PokemonReadService`) y `raid` (entidad JPA en `domain/`, puerto `RaidRepository`, `RaidPage`, `RaidResponseAssembler`). Ver también `AGENTS.md`: la entidad JPA es el agregado, los servicios no reciben DTOs web ni devuelven DTOs web, y los puertos de salida devuelven tipos propios sin Spring Data/JPA/web.

## Goals / Non-Goals

**Goals:**

- Que `gym` cumpla la estructura `domain/` + `application/` + `adapter/` sin fugas de infraestructura en aplicación.
- Que `raid` consuma `gym` a través de su capa de aplicación (`GymReadService`), espejo de `PokemonDirectoryAdapter`.
- Preservar exactamente el comportamiento observable: filtros, paginación, códigos de estado y JSON.

**Non-Goals:**

- Migrar `level` (sigue pendiente y fuera de alcance).
- Cambios de API, esquema de base de datos, migraciones Flyway o frontend.
- Casos de uso de escritura, validaciones nuevas sobre coordenadas ni consultas nuevas.
- Añadir pruebas de arquitectura automatizadas (no existe ArchUnit en el proyecto).

## Decisions

### 1. Mapeo de artefactos

| Hoy | Destino |
|---|---|
| `gym/entity/Gym.java` | `gym/domain/Gym.java` (mapeo JPA intacto) |
| `gym/exception/GymNotFoundException.java` | `gym/domain/exception/GymNotFoundException.java` |
| `gym/model/GpsCoordinates.java` | `gym/domain/GpsCoordinates.java` |
| `gym/service/GymService.java` | `gym/application/GymReadService.java` |
| — (nuevo) | `gym/application/GymView.java` y `gym/application/port/out/{GymRepository,GymPage}.java` |
| `gym/repository/GymJpaRepository.java` | `gym/adapter/out/persistence/GymJpaRepository.java` |
| — (nuevo) | `gym/adapter/out/persistence/GymRepositoryAdapter.java` |
| `gym/web/GymController.java` | `gym/adapter/in/web/GymController.java` |
| `gym/response/{GymResponse,GymPageResponse}.java` | `gym/adapter/in/web/` (mismo nombre) |
| — (nuevo) | `gym/adapter/in/web/GymResponseAssembler.java` |

### 2. Un solo servicio de lectura y una sola view

`GymReadService` reemplaza a `GymService` porque el catálogo es solo lectura (sin escrituras ni comandos). Expone `search(...)`, `getGym(UUID)` (lanza `GymNotFoundException`), `findById(UUID)` (`Optional`), `findAllByIds(Collection<UUID>)` y `exists(UUID)`, todos devolviendo `GymView`/`GymPage<GymView>`. Se usa una única `GymView` porque listado y detalle tienen exactamente el mismo shape; dividirla en summary/detail como en `pokemon` duplicaría campos sin valor.

Alternativa descartada: mantener `GymService` moviendo solo paquetes — no resuelve la fuga de `Page`/`Specification` ni la delegación desde `raid`.

### 3. Puerto `GymRepository` y `GymPage`

El puerto devuelve el agregado `Gym` y `GymPage<Gym>` (record propio: `content, page, size, totalElements, totalPages`, mismo orden que `RaidPage`/`PokemonPage`), sin tipos de Spring Data. Se nombra `GymRepository` (no `GymCatalog`) porque la fuente es PostgreSQL, a diferencia del catálogo externo de `pokemon`. Métodos: `search(city, search, page, size)`, `findById`, `findAllByIds`, `exists`. `GymRepositoryAdapter` es el único dueño del dispatch de filtros y del `Specification` (ciudad exacta + búsqueda case-insensitive sobre nombre/dirección, combinables), trasladado tal cual desde `GymService`, y traduce `Page<Gym>` → `GymPage`.

Alternativa descartada: que el puerto devolviera `GymView` directamente — movería el mapeo de dominio a la capa de persistencia y rompería la simetría con `PokemonCatalog`/`RaidRepository`.

### 4. `GpsCoordinates` en dominio

Es un value object inmutable y sin comportamiento; vive en `domain/` y `GymView` lo anida (`coordinates`), igual que `GymResponse`. Así `GymResponseAssembler` solo traslada campos. Alternativa descartada: mantenerlo en `adapter/in/web` — obligaría a que las views llevaran latitud/longitud planas y el assembler construyera coordenadas en dos sitios.

### 5. `Gym` sigue siendo la entidad JPA en `domain/`

No se introduce una entidad de persistencia separada ni un `@Embeddable` para coordenadas: la latitud/longitud siguen siendo columnas escalares, como en `Raid`. Convertir `Gym` en record de dominio (patrón de `Pokemon`) exigiría duplicar el modelo de persistencia, contra la regla de que la entidad JPA es el agregado.

### 6. `GymDirectoryAdapter` delega en `GymReadService` (opción A)

`raid` deja de importar `gym.entity.Gym` y `gym.repository.GymJpaRepository`. Delega `exists`/`findById`/`findAllByIds` en `GymReadService` y traduce la `GymView` de `gym` a la `GymView` propia de `raid` (ambas existen en paquetes distintos; el mapeo es explícito). La alternativa B (seguir delegando en el repositorio JPA) se descartó por decisión explícita durante la exploración: dejaba la asimetría con `pokemon` y el acoplamiento directo a persistencia ajena.

### 7. Assembler web

`GymResponseAssembler` (utilidad estática, como `RaidResponseAssembler`) mapea `GymView` → `GymResponse` y `GymPage<GymView>` → `GymPageResponse`. Se eliminan `GymResponse.from(Gym)` y `GymPageResponse.from(Page<Gym>)`. El controller conserva validación `@Min(0)`, el clamp de `size` a `Pagination.MAX_PAGE_SIZE` y los mismos endpoints.

### 8. Tests

- `GymReadServiceTest` (mock de `GymRepository`): traducción de `GymPage`, excepción en `getGym`, delegación de `findById`/`findAllByIds`/`exists`.
- `GymRepositoryAdapterTest` (mock de `GymJpaRepository`): dispatch por filtros (sin filtros → `findAll(pageable)`; solo ciudad → `findByCity`; con búsqueda → `findAll(Specification, pageable)`) y traducción `Page` → `GymPage`. La semántica de los predicados queda cubierta por el test de integración existente.
- `GymControllerTest` se mueve a `adapter/in/web/` sin cambiar aserciones (Testcontainers sigue verificando paginación, clamp y 400).
- `GymDirectoryAdapterTest` se reescribe mockeando `GymReadService` en lugar de `GymJpaRepository`.
- Se actualizan imports en `GlobalExceptionHandler` y en tests de `raid` que referencian `gym.entity`/`gym.repository` (p. ej. `RaidRepositoryTest`).

## Risks / Trade-offs

- [Regresión en el `Specification`] → Mitigación: traslado literal del código y `GymControllerTest` de integración intacto.
- [Metadatos de página desalineados entre `GymPage` y `GymPageResponse`] → Mitigación: el assembler mapea `page`→`pageNumber` y `size`→`pageSize` explícitamente; el test de integración verifica el clamp.
- [Colisión de nombres `GymView` entre features] → Mitigación: imports completos en el adapter de `raid` y mapeo campo a campo.
- [Imports rotos por el movimiento de paquetes] → Mitigación: compilar y correr la suite completa de backend; no hay ArchUnit, así que la dirección de dependencias se verifica revisando imports en `application/` (sin JPA/Spring Data/web).
- [Rollback innecesario de datos] → Sin migración de datos ni de esquema: el cambio es solo de organización de código.

## Migration Plan

1. Mover `domain/` (entidad, excepción, `GpsCoordinates`) y crear puerto + views.
2. Crear `GymRepositoryAdapter` con el `Specification` y `GymReadService`.
3. Mover el adapter web y crear `GymResponseAssembler`; ajustar `GlobalExceptionHandler`.
4. Cambiar `GymDirectoryAdapter` de `raid` a delegar en `GymReadService`.
5. Migrar/actualizar tests y correr la suite de backend hasta verde.
6. Rollback: revertir el commit (sin cambios de datos, API ni esquema).

## Open Questions

Ninguna: las decisiones abiertas durante la exploración (opción A de delegación, una sola view, `GpsCoordinates` en dominio) quedaron resueltas antes de capturar el cambio.
