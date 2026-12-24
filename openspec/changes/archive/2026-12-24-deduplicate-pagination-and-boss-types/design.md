# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el código:

- `Raid.bossTypes` es un `String` CSV (columna `boss_types`, `VARCHAR(100)`). La escritura normaliza `List<String>` → CSV en `Raid.normalizeBossTypes`; la lectura deshace ese paso en un método privado `splitTypes` duplicado en `RaidReadService:204` y `RaidWriteService:215`, idéntico en las dos copias.
- `RaidPage` (`raid/application/port/out`), `GymPage` (`gym/application`, inconsistente: no está en `port/out`) y `PokemonPage` (`pokemon/application/port/out`) son records con la misma forma `(content, page, size, totalElements, totalPages)`. Cada uno se usa en 9 archivos (puerto, servicio, adapter, controller, assembler y tests).
- Ya existe un paquete `com.raids.pkmn.shared` para utilidades transversales sin estado de feature (`shared/geo/GeoDistance`, `shared/web/Pagination`), y `AGENTS.md` exige que la aplicación no conozca tipos de Spring Data.

## Goals / Non-Goals

**Goals:**

- Una única definición de paginación de aplicación y una única definición del parseo de tipos del jefe, con la representación CSV encapsulada en el dominio.
- Cero cambio de comportamiento observable: misma semántica de parseo (nulo/blanco → lista vacía; recorte de espacios; descarte de elementos vacíos) y misma paginación (campos, orden y cálculo de `totalPages` por feature).

**Non-Goals:**

- Unificar los `*PageResponse` de `adapter/in/web`: son tipos de borde por feature, con contenido tipado distinto y contrato JSON propio.
- Introducir una factory `from(Page)` de Spring Data en el shared: eso filtraría Spring Data a la capa de aplicación.
- Cambiar la persistencia, la API REST, el frontend ni la semántica de `normalizeBossTypes`.

## Decisions

### 1. El parseo de tipos vive en el dominio

`Raid` expone `List<String> getBossTypes()` que parsea el CSV almacenado (inverso de `normalizeBossTypes`); se retira el accessor que devolvía el `String` crudo. Los servicios de raid llaman directamente a `raid.getBossTypes()` y borran `splitTypes` (y el import de `Arrays` si queda huérfano).

- *Alternativa considerada*: una utilidad estática en `raid/application` (p. ej. `BossTypesCsv`). Descartada: duplica la frontera entre representación persistida y dominio y deja el CSV visible fuera del agregado, cuando el dominio ya posee la otra mitad de la conversión.
- Los tests que afirmaban el CSV crudo (`RaidTest`, `RaidRepositoryTest`) pasan a afirmar la lista descompuesta; la normalización sigue cubierta por los tests de `normalizeBossTypes` existentes.

### 2. `Page<T>` compartido en `shared/pagination`

Un único record genérico `com.raids.pkmn.shared.pagination.Page<T>` con la misma forma y una factory estática `of(content, page, size, totalElements, totalPages)` sin tipos de Spring Data. Los tres adapters mapean los campos de su fuente (`Page` de Spring Data o corte en memoria del catálogo Pokémon, que conserva su propio cálculo de `totalPages`) mediante `Page.of(...)`; los puertos y servicios referencian `Page`.

- *Alternativa considerada*: mantener los `*Page` por feature (aislamiento hexagonal estricto). Descartada tras decidir unificar: la forma es idéntica y un sobre de paginación genérico no es una view de dominio; además `GymPage` ya no cumplía la convención de ubicación en `port/out`.
- *Alternativa considerada*: factory `from(Page<T>)` en el shared. Descartada: importaría `org.springframework.data.domain.Page` a la capa de aplicación.
- La factory `of` con los cinco componentes preserva exactamente el cálculo de cada adapter: no se introduce una regla única de `totalPages` que pudiera cambiar el comportamiento de Pokémon (corte en memoria) frente a los adapters JPA.

### 3. Migración mecánica, feature por feature

El cambio se aplica en orden: (1) `Page` compartido y migración de gym, (2) pokemon, (3) raid, (4) parseo de tipos en el dominio. Cada paso deja la suite verde antes de seguir, para aislar regresiones.

## Risks / Trade-offs

- [Un `Page` compartido acopla las tres features a un tipo común] → Mitigación: es un record inmutable de cinco campos primitivos/lista; un cambio futuro de forma exige tocar los tres adapters, pero es un cambio deliberado y visible, no una divergencia silenciosa. Se acepta el acoplamiento a cambio de eliminar la triple definición.
- [El refactor toca ~27 archivos y puede introducir errores de tipeo en imports] → Mitigación: migración por feature con la suite en verde entre pasos; `Page` y `*Page` son nombres distintos por paquete, así que un import residual compila y se detecta en la revisión de cada paso.
- [Cambiar `getBossTypes()` de `String` a `List<String>` rompe tests que afirmaban el CSV] → Mitigación: solo 3 asserts (`RaidTest` ×2, `RaidRepositoryTest` ×1); se actualizan a la lista y se añade cobertura del parseo (nulo/blanco, espacios, elementos vacíos) si no queda cubierta por los tests de servicios.

## Migration Plan

Sin despliegue ni migración de datos: es un refactor de código fuente en una sola rama. Rollback: revertir el commit del cambio; no hay estado persistido ni contrato externo afectado.
