# Design

## Context

Ver `proposal.md` para la motivación. Estado actual: `level` usa paquetes planos y `LevelService` conoce Spring Data (`LevelJpaRepository`) y devuelve la entidad `Level`; `LevelResponse.from(Level)` mapea la entidad en el borde web. `raid` ya está desacoplado de `level` a través de su propio puerto consumidor `LevelDirectory` + `LevelDirectoryAdapter`, que importa la entidad y el repositorio JPA de `level`. Las referencias del patrón son `gym` (solo lectura, `GymRepository`, `GymReadService`, `GymResponseAssembler`) y `pokemon` (solo lectura, `PokemonCatalog`, `PokemonReadService`). Ver también `AGENTS.md`: la entidad JPA es el agregado, los servicios no reciben DTOs web ni devuelven DTOs web, y los puertos de salida devuelven tipos propios sin Spring Data/JPA/web.

## Goals / Non-Goals

**Goals:**

- Que `level` cumpla la estructura `domain/` + `application/` + `adapter/` sin fugas de infraestructura en aplicación.
- Que la única capacidad del puerto de salida sea la consulta del catálogo activo, sin exponer el estado `"A"` ni el método derivado de Spring Data al servicio.
- Preservar exactamente el comportamiento observable: filtro de activos, orden del catálogo, campos JSON y autenticación.

**Non-Goals:**

- Cambios de API, esquema de base de datos, migraciones Flyway o frontend.
- Consultas nuevas (detalle por id, `exists`, `findAllByIds`), casos de uso de escritura ni tipado del `status` como enum de dominio.
- Añadir pruebas de arquitectura automatizadas (no existe ArchUnit en el proyecto).

## Decisions

### 1. Mapeo de artefactos

| Hoy | Destino |
|---|---|
| `level/entity/Level.java` | `level/domain/Level.java` (mapeo JPA intacto) |
| `level/service/LevelService.java` | `level/application/LevelReadService.java` |
| — (nuevo) | `level/application/LevelView.java` y `level/application/port/out/LevelRepository.java` |
| `level/repository/LevelJpaRepository.java` | `level/adapter/out/persistence/LevelJpaRepository.java` |
| — (nuevo) | `level/adapter/out/persistence/LevelRepositoryAdapter.java` |
| `level/web/LevelController.java` | `level/adapter/in/web/LevelController.java` |
| `level/response/LevelResponse.java` | `level/adapter/in/web/LevelResponse.java` (record plano) |
| — (nuevo) | `level/adapter/in/web/LevelResponseAssembler.java` |

### 2. Un solo servicio de lectura y una sola view

`LevelReadService` reemplaza a `LevelService` porque el catálogo es solo lectura (sin escrituras ni comandos). Expone `getLevels()` devolviendo `List<LevelView>`, mapeando cada `Level` del agregado a la view. Se usa una única `LevelView` (`id`, `description`, `icon`, `status`) porque el feature solo tiene el listado; no hay detalle ni summary que diferenciar.

Alternativa descartada: mantener `LevelService` moviendo solo paquetes — no resuelve la dependencia sobre `LevelJpaRepository` ni el mapeo de entidad a DTO en el borde web.

### 3. Puerto `LevelRepository` con un único método

El puerto expone `List<Level> findActiveLevels()`: devuelve el agregado `Level` sin tipos de Spring Data. El método encapsula la capacidad que el caso de uso necesita ("el catálogo activo"), de modo que el estado `"A"` y el query derivado `findByStatusOrderByOrderAsc` quedan encapsulados en `LevelRepositoryAdapter`. Se nombra `LevelRepository` (no `LevelCatalog`) porque la fuente es PostgreSQL, a diferencia del catálogo externo de `pokemon`.

Alternativas descartadas:

- `findByStatusOrderByOrderAsc(String)` en el puerto: filtraría el literal `"A"` y el nombre de Spring Data hacia la aplicación.
- Añadir `findById`/`findAllByIds`/`exists` al puerto para servir a `raid`: capacidad especulativa; `raid` ya tiene su propio puerto `LevelDirectory` y su adapter, y `LevelReadService` no debería crecer por consumidores ajenos (YAGNI).

### 4. `Level` sigue siendo la entidad JPA en `domain/`

No se introduce una entidad de persistencia separada: la entidad JPA es el agregado, como en `gym` y `raid`. El campo `order` sigue sin exponerse en la API (ni en `LevelView` ni en `LevelResponse`).

### 5. `LevelDirectoryAdapter` solo cambia de import

`raid/adapter/out/directory/LevelDirectoryAdapter` sigue implementando `LevelDirectory` delegando en `LevelJpaRepository` y mapeando entidad → `LevelView` de `raid`; únicamente se actualiza el import a `level/adapter/out/persistence/LevelJpaRepository`. A diferencia de la migración de `gym` (donde `GymDirectoryAdapter` pasó a delegar en `GymReadService`), aquí no hay equivalente: `LevelReadService` no expone `findById`/`exists`/`findAllByIds`, y `AGENTS.md` reserva el conocimiento de repositorios y tipos de otra feature a los adapters de salida. Añadir esas consultas a `level` solo para satisfacer a `raid` duplicaría la capacidad de `LevelDirectory` y rompería la simetría puerto-en-el-consumidor.

### 6. Assembler web

`LevelResponseAssembler` (utilidad estática, como `GymResponseAssembler`) mapea `LevelView` → `LevelResponse`. Se elimina `LevelResponse.from(Level)`. El controller conserva el endpoint `GET /api/v1/levels` y el mapeo de la lista con `stream().map(...)`.

### 7. Tests

- `LevelReadServiceTest` (mock de `LevelRepository`): delegación en `findActiveLevels()` y mapeo a `LevelView` preservando el orden del catálogo.
- `LevelRepositoryAdapterTest` (mock de `LevelJpaRepository`): verifica que el adapter llama a `findByStatusOrderByOrderAsc("A")` y devuelve la lista tal cual. Es deliberadamente ligero: el adapter es una delegación sin lógica adicional, pero el test fija dónde vive el literal `"A"`.
- `LevelControllerTest` se mueve a `adapter/in/web/` sin cambiar aserciones (Testcontainers sigue verificando los 7 niveles activos, el orden y el 401).

## Risks / Trade-offs

- [Imports rotos por el movimiento de paquetes] → Mitigación: compilar y correr la suite completa de backend; no hay ArchUnit, así que la dirección de dependencias se verifica revisando imports en `application/` (sin JPA/Spring Data/web).
- [Regresión en el filtro de activos u orden del catálogo] → Mitigación: `LevelControllerTest` de integración intacto y `LevelRepositoryAdapterTest` fijando la llamada con `"A"`.
- [Rollback innecesario de datos] → Sin migración de datos ni de esquema: el cambio es solo de organización de código.

## Migration Plan

1. Mover `Level` a `domain/` y crear `LevelView` + puerto `LevelRepository`.
2. Mover `LevelJpaRepository`, crear `LevelRepositoryAdapter` y `LevelReadService`; eliminar `LevelService`.
3. Mover el adapter web y crear `LevelResponseAssembler`; actualizar el import en `LevelDirectoryAdapter`.
4. Migrar/actualizar tests y correr la suite de backend hasta verde.
5. Rollback: revertir el commit (sin cambios de datos, API ni esquema).

## Open Questions

Ninguna: las decisiones abiertas durante la exploración (puerto con un único método, sin consultas nuevas ni tipado del `status`, `LevelDirectoryAdapter` solo cambia de import) quedaron resueltas antes de capturar el cambio.
