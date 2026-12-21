# Design

## Context

Ver `proposal.md` — Why. Estado actual y restricciones que condicionan el
diseño:

- `pokemon` es un catálogo **solo de lectura, sin JPA ni escritura**: su
  única fuente es `PokemonDataLoader` (snapshot `classpath:pokemons.json`
  cargado en `@PostConstruct` + refresco asíncrono en un thread virtual
  desde PokeAPI, conservando el snapshot si la API falla). El catálogo vive
  en un campo `volatile` de la lista y `PokemonRepositoryImpl` filtra y
  pagina en memoria sobre esa lista.
- El único consumidor cruzado es `raid`: `PokemonDirectoryAdapter`
  implementa el puerto consumidor `PokemonDirectory` (vocabulario
  `int bossId`) pero delega en `pokemon.repository.PokemonRepository` y
  mapea `PokemonInfoRecord`/`PokemonSprites`, acoplando el adapter de
  `raid` al repositorio y al modelo del catálogo.
- `PokemonInfoRecord` es en realidad un DTO de deserialización (el snapshot
  JSON se deserializa directo en él y `PokemonSprites` lleva
  `@JsonProperty` de Jackson); no tiene comportamiento de dominio.
- Referencia: la feature `raid` ya migrada a hexagonal lite
  (`domain/`/`application/`/`adapter/`, puertos sin tipos de Spring Data,
  `RaidPage<T>` propio, assembler en `in/web`).

## Goals / Non-Goals

**Goals:**

- Aplicar la misma estructura hexagonal lite a `pokemon`, adaptada a un
  catálogo de solo lectura sin persistencia: `domain/`, `application/` y
  `adapter/{in,out}`, sin inventar capas de escritura o JPA inexistentes.
- Eliminar el patrón provider-side: ningún consumidor (incluido `raid`)
  depende de `PokemonRepository` ni de tipos de `pokemon.model`/`response`.
- Mantener el contrato observable intacto: rutas, payloads JSON, paginación,
  códigos de estado y comportamiento del loader.

**Non-Goals:**

- Cambios de comportamiento, de API o de `application.yml`; migración de
  `gym` o `level`; tests de arquitectura (ArchUnit) nuevos; cambios en el
  frontend.

## Decisions

### 1. Mapa de paquetes destino

```
pokemon/
  domain/
    Pokemon.java                     (record: id, name, types, spriteUrl, sprites)
    PokemonSprites.java              (valor de dominio, sin Jackson)
    exception/PokemonNotFoundException.java
  application/
    PokemonReadService.java          (único caso de uso; solo lectura)
    PokemonSummaryView.java          (id, name, types, spriteUrl)
    PokemonDetailView.java           (id, name, types, frontDefault, frontShiny)
    port/out/
      PokemonCatalog.java            (puerto de salida del catálogo)
      PokemonPage.java               (página propia, sin Spring Data)
  adapter/
    in/web/
      PokemonController.java
      PokemonResponseAssembler.java  (views -> DTOs web)
      PokemonResponse.java  PokemonSummary.java  PokemonPageResponse.java
      PokemonSprites.java            (DTO web propio, con @JsonProperty)
    out/catalog/
      PokemonCatalogAdapter.java     (ex-PokemonRepositoryImpl, en memoria)
      PokemonDataLoader.java         (snapshot + refresco PokeAPI)
      PokemonProperties.java
```

Alternativa descartada: copiar `raid` 1:1 (`out/persistence`, servicio de
escritura y comandos) — no hay JPA ni escritura que alojar, y crear esas
capas vacías sería forma sin función.

### 2. El puerto de salida devuelve dominio, no views

`PokemonCatalog` declara `findAll`/`findAllBySearch` (devuelven
`PokemonPage<Pokemon>`), `findById` y `findAllByIds`, sobre el record de
dominio `Pokemon`. Es el mismo precedente que `RaidRepository`, que
devuelve el agregado `Raid` y `RaidPage<Raid>`.

- Alternativa descartada: que el puerto devuelva las views de aplicación
  (`PokemonSummaryView`/`PokemonDetailView`) — mezclaría el mapeo de
  presentación en el adapter de salida y dejaría al servicio sin rol de
  traducción; además obligaría al adapter a conocer dos formas de vista
  (lista y detalle) para un mismo catálogo.

`PokemonPage<T>` replica la forma de `RaidPage<T>` (`content`, `page`,
`size`, `totalElements`, `totalPages`) para que la aplicación no importe
`org.springframework.data.domain.*`. El filtro case-insensitive por nombre
y el corte de página viven en `PokemonCatalogAdapter` (traduce la lista
del loader a `PokemonPage`), sin `Pageable`/`PageableExecutionUtils`.

### 3. Views de aplicación planas, sin tipos de dominio

`PokemonSummaryView` y `PokemonDetailView` son records de la aplicación.
El detalle lleva `frontDefault`/`frontShiny` planos (como `PokemonView`
de `raid`), no el `PokemonSprites` del dominio: si el Pokémon no trae
sprites, ambos campos son `null` y el assembler reproduce el
` sprites: null` actual. Así la aplicación no filtra ni expone el tipo de
dominio en sus salidas.

`PokemonReadService` expone cuatro métodos, todos mapeando dominio →
views:

- `search(String, int, int)` → `PokemonPage<PokemonSummaryView>`
  (búsqueda en blanco/nula delega en `findAll`).
- `getPokemon(Long)` → `PokemonDetailView`, lanzando
  `PokemonNotFoundException` (camino web).
- `findById(Long)` → `Optional<PokemonDetailView>` y
  `findAllByIds(Collection<Long>)` → `Map<Long, PokemonDetailView>`
  (camino tolerante de `raid`, que no trata un jefe ausente como error).

Alternativa descartada: un único método `getPokemon` con `Optional` para
ambos caminos — obligaría al controller a traducir el `Optional` a la
excepción, moviendo la regla de "no encontrado" fuera del servicio.

### 4. El loader deja de deserializar en el dominio

`PokemonDataLoader` sigue siendo el dueño del `volatile List<Pokemon>`
y del refresco asíncrono, pero el snapshot JSON se deserializa en records
privados anidados del adapter (`SnapshotPokemon`/`SnapshotSprites`) y se
mapea a `Pokemon` de dominio; el camino PokeAPI ya construye el dominio
directo en `toPokemonInfo`. El dominio queda sin anotaciones de Jackson.

- Alternativa descartada: conservar `PokemonInfoRecord` como record de
  dominio con `@JsonProperty` — funciona, pero mantiene el acoplamiento
  Jackson → dominio que este refactor busca eliminar; el coste es un único
  mapeo de snapshot.

### 5. El adapter de entrada concentra el mapeo web

`PokemonResponseAssembler` (estático, como `RaidResponseAssembler`) mapea
`PokemonPage<PokemonSummaryView>` → `PokemonPageResponse` y
`PokemonDetailView` → `PokemonResponse` (construyendo el DTO web
`PokemonSprites` propio solo cuando hay al menos un sprite no nulo).
`PokemonController` conserva validación, valores por defecto y el tope
`Pagination.MAX_PAGE_SIZE`, y deja de llamar a los métodos
`from(...)` de las respuestas.

### 6. `PokemonDirectoryAdapter` delega en la aplicación de `pokemon`

El adapter de `raid` pasa a depender de `PokemonReadService` (punto de
entrada de aplicación de `pokemon`) en lugar de `PokemonRepository`, y
traduce `PokemonDetailView` → `PokemonView` de `raid` conservando la
conversión `int bossId` ↔ `Long` y la inclusión de entradas sin sprites
(como `PokemonView(null, null)`). El puerto `PokemonDirectory` y sus
views no cambian.

- Alternativa descartada: depender directamente del puerto de salida
  `PokemonCatalog` de `pokemon` — es un puerto *saliente* de `pokemon`;
  un adapter dirigido de `raid` debería entrar por la aplicación, no
  cruzar la dirección de dependencia.
- Alternativa descartada: mantener la delegación al repositorio con el
  nuevo nombre — perpetúa el patrón provider-side que `AGENTS.md`
  prohíbe duplicar.

### 7. Solo se actualizan imports fuera de `pokemon`

`RaidsPkmnApplication` (`@EnableConfigurationProperties` de
`PokemonProperties`) y `GlobalExceptionHandler` (`PokemonNotFoundException`)
cambian únicamente el paquete importado. `application.yml` no cambia.

## Risks / Trade-offs

- [Regresiones por mover clases y renombrar el record de dominio] →
  Mitigation: ejecutar la suite completa de backend (incluido
  `PokemonControllerTest` con Testcontainers y
  `PokemonDirectoryAdapterTest`) y mantener los tests como red de
  seguridad sin cambiar sus aserciones.
- [El mapeo snapshot → dominio introduce un camino nuevo de
  deserialización] → Mitigation: `PokemonDataLoaderTest` cubre carga de
  snapshot sin red y refresco; el mapeo se verifica contra
  `test-pokemons.json` existente.
- [Semántica de sprites `null` o ausentes se pierde en la traducción a
  views planas] → Mitigation: preservar el comportamiento actual en el
  assembler y en `PokemonDirectoryAdapter` (ambos ya tienen tests de
  sprites nulos en `raid`); un detalle con sprites ausentes sigue
  serializándose como `sprites: null`.
- [Paginación en el adapter con `start >= tamaño` o página vacía] →
  Mitigation: conservar la lógica de corte de `PokemonRepositoryImpl`
  (página vacía con totales correctos) y sus tests de paginación.

## Migration Plan

Refactor en un único cambio, sin despliegue por fases ni feature flags
(no hay cambios de base de datos, configuración ni API):

1. Mover/crear la estructura de `pokemon` y reescribir los adapters y el
   servicio según las decisiones anteriores.
2. Reemplazar la dependencia de `PokemonDirectoryAdapter` por
   `PokemonReadService` y actualizar los tests de paquetes.
3. Compilar y ejecutar la suite completa de backend; corregir regresiones
   solo dentro del alcance.
4. Actualizar la nota de migración pendiente de `AGENTS.md`.

Rollback: revertir el commit del refactor (no hay migraciones ni datos
que revertir).

## Open Questions

<!-- Ninguna: las decisiones abiertas en la exploración (dominio sin
     Jackson, views planas, puerto devolviendo dominio, delegación en el
     servicio de lectura) quedaron resueltas arriba. -->
