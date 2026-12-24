# Design

## Context

Ver `proposal.md` para el motivo. Estado actual relevante:

- `raid/adapter/out/directory/LevelDirectoryAdapter` inyecta `LevelJpaRepository` y mapea la entidad `Level` a `raid.LevelView`; `exists`/`findById`/`findAllByIds` no filtran por estado.
- `level/application/LevelReadService` solo expone `getLevels()` y el puerto `LevelRepository` solo `findActiveLevels()`; el estado activo (`"A"`) vive únicamente en `LevelRepositoryAdapter` sobre `findByStatusOrderByOrderAsc`.
- `GymDirectoryAdapter`/`PokemonDirectoryAdapter` delegan en `GymReadService`/`PokemonReadService`, cuyos puertos de persistencia ya modelan `findById`/`findAllByIds`/`exists` (en `gym`, acotados a `ACTIVO`).
- La semántica de rechazo ya existe: `RaidWriteService.create` lanza `UnknownLevelException` (HTTP 400) cuando `levelDirectory.exists` es `false`; las lecturas ya toleran nivel ausente (`orElse(null)` / `levels.get(...)`).

## Goals / Non-Goals

**Goals:**

- Que los tres métodos de `LevelDirectory` resuelvan solo niveles activos, con la regla de activo encapsulada en `level`.
- Que `LevelDirectoryAdapter` deje de conocer `LevelJpaRepository` y la entidad `Level`, igual que los otros directorios.

**Non-Goals:**

- Cambios en la API REST, en el seed de Flyway (Nivel 2 seguirá inactivo) o en el frontend.
- Introducir escritura ni administración de niveles; el catálogo sigue siendo solo de lectura.
- Filtrar por estado en los directorios de `gym`/`pokemon` (fuera de alcance de este hallazgo).

## Decisions

### 1. Consultas activas en el puerto, no filtrado en memoria

**Decisión**: añadir a `LevelRepository` métodos acotados a activos — `exists(UUID)`, `findById(UUID)` y `findAllByIds(Collection<UUID>)` devolviendo el agregado `Level` — y a `LevelJpaRepository` consultas derivadas por estado (`existsByIdAndStatus`, `findByIdAndStatus`, `findByIdInAndStatus`), manteniendo `"A"` como constante privada de `LevelRepositoryAdapter`.

**Alternativa descartada**: implementar `exists`/`findById`/`findAllByIds` en `LevelReadService` filtrando el resultado de `findActiveLevels()`. El catálogo es diminuto (5 filas sembradas), así que funcionaría, pero cargaría todo el catálogo en cada validación de creación y duplicaría la lógica de filtrado fuera de la única capa que hoy conoce el estado activo. Las consultas derivadas mantienen la simetría con `GymRepository` y dejan el filtrado en persistencia, donde ya vive.

### 2. `LevelReadService` como fachada de directorio

**Decisión**: `LevelReadService` expone `exists`, `findById` y `findAllByIds` devolviendo `level.LevelView` (mismo mapeo `toView` que `getLevels`), espejando la superficie de `GymReadService`. `LevelDirectoryAdapter` delega ahí y traduce `level.LevelView` → `raid.LevelView` campo a campo, como ya hace `GymDirectoryAdapter` entre sus dos `GymView`.

**Alternativa descartada**: filtrar por `status` dentro de `LevelDirectoryAdapter` manteniendo la dependencia JPA. Corregiría el bug pero conservaría el acoplamiento que el hallazgo denuncia y haría que el adapter conociera la semántica de estado de otra feature.

### 3. Los tres métodos filtran, no solo `exists`

**Decisión**: `findById` y `findAllByIds` también devuelven solo activos. Una raid histórica cuyo nivel se desactivó se lee con el nivel ausente (comportamiento ya soportado por `RaidReadService`/`RaidWriteService.toResponse`), en lugar de mantener dos variantes de consulta según el camino de escritura/lectura.

## Risks / Trade-offs

- [Una raid ya creada con un nivel que luego se desactive pierde el nivel en su respuesta] → Mitigación: es la decisión confirmada en exploración y el código ya tolera nivel nulo; el delta de spec lo fija como comportamiento esperado.
- [Consultas derivadas con `In` + `Status` mal nombradas no se resuelven en Spring Data] → Mitigación: los tests de `LevelRepositoryAdapterTest` verifican la delegación con el estado `"A"`; el arranque de la aplicación falla de inmediato si el nombre derivado no resuelve.
- [Cambiar el constructor de `LevelDirectoryAdapter` rompe inyección si `LevelReadService` no es bean] → Mitigación: ya es `@Service`; el test del adapter se reorienta a mockear `LevelReadService` y `RaidWriteService`/`RaidReadService` no cambian (consumen el puerto `LevelDirectory`).

## Migration Plan

Cambio puramente interno, sin migración de datos ni despliegue en fases: se compila y se despliega con el resto del backend. Rollback: revertir el commit; no hay estado persistido nuevo que deshacer.
