# Design

## Context

See proposal.md - Why. Estado verificado del código (informe 2026-12-18, puntos 1 y 9):

- `RaidService` inyecta `GymJpaRepository` y `LevelJpaRepository` (features `gym` y `level`)
  y las usa en tres puntos: `create()` (`existsById` × 2), `listActive()` (`findAllByIds` en
  lote × 2) y `toResponse(raid, username)` (`findById` × 2).
- `RaidService.create(RaidCreateRequest, String)` importa el DTO de `raid.web` (inversión
  service → web). `RaidController` es quien recibe el `@RequestBody` validado.
- Precedente ya existente: `raid` consume `pokemon.repository.PokemonRepository`, una
  **interfaz** (no la implementación JPA/memoria). `gym` y `level` no tienen esa capa.
- `PokemonRepositoryImpl.findById` es O(n) sobre la lista en memoria de `PokemonDataLoader`;
  `listActive()` llama `findById` por cada `bossId` distinto de la página (O(n·k)).
- `PokemonDataLoader` mantiene el catálogo en un campo `volatile List` reemplazado de forma
  atómica por el refresco asíncrono post-arranque (change `speed-up-pokemon-catalog-loading`).
- Las demás features (`gym`, `level`, `pokemon`) no tienen dependencias cruzadas: solo
  `raid` las tiene.

Restricciones del proyecto (AGENTS.md): Java 21 + Spring Boot 4, principios SOLID, seguir los
skills del repo (`hexagonal-architecture`, `707-technologies-hexagonal-architecture`).
El skill de hexagonal establece: los puertos de salida viven en la capa de aplicación
(consumidor) y modelan capacidades, no tecnologías; la dirección de dependencias es hacia el
núcleo.

## Goals / Non-Goals

**Goals:**

- `RaidService` depende solo de abstracciones que le pertenecen (puertos) y de su propio
  contrato de entrada (command); cero imports de `raid.web` y cero inyección de repositorios
  ajenos en el servicio.
- Lookup de Pokémon en `listActive()` en una sola pasada sobre el catálogo (O(n) por página,
  no O(n·k)).
- Comportamiento externo idéntico: misma API, mismos códigos, mismos eventos SSE.

**Non-Goals:**

- No se introducen herramientas de enforcement de fronteras (ArchUnit, Spring Modulith):
  el proyecto no las usa y sería ampliar alcance. Queda como evolución futura si el backend
  se modulariza.
- No se tocan `gym`, `level` ni sus repositorios (ni se les añade capa de interfaz).
- No se optimiza `findById` de una sola entrada (`toResponse`): se llama solo en
  creación/confirmación/borrado, fuera del camino caliente.
- No se cambia la estrategia de refresco del catálogo Pokémon (loader asíncrono).

## Decisions

### D1. Command propio del feature `raid` en la capa de aplicación

`RaidCreateCommand` (record) vive en `com.raids.pkmn.raid.service`, con los mismos campos
que `RaidCreateRequest` pero **sin** anotaciones de Bean Validation: la validación sigue
siendo responsabilidad del borde web (`@Valid` sobre `RaidCreateRequest` en el controller).
`RaidController.create()` mapea request → command y llama a `raidService.create(command, username)`.

- *Por qué en `raid/service`*: el skill de hexagonal sitúa el contrato de entrada del caso de
  uso en la capa de aplicación; el feature no tiene paquete `model` propio (ese patrón es de
  `pokemon`, para entidades del catálogo).
- *Alternativas descartadas*: mantener `RaidCreateRequest` como parámetro (inversión de
  layering, el hallazgo original); DTO compartido en `shared` (acopla features entre sí).

### D2. Puertos de salida definidos en el consumidor (`raid/port`), adapters finos en `raid`

Interfaces y views en `com.raids.pkmn.raid.port`. Los puertos devuelven **views propias de
`raid`** (records sin dependencias de otras features), no entidades ajenas:

```java
public record GymView(UUID id, String name, String address, String city,
                      double latitude, double longitude) {}

public record LevelView(UUID id, String description, String icon, String status) {}

public record PokemonView(String frontDefault, String frontShiny) {}

public interface GymDirectory {
    boolean exists(UUID gymId);
    Optional<GymView> findById(UUID gymId);
    Map<UUID, GymView> findAllByIds(Collection<UUID> gymIds);
}

public interface LevelDirectory {
    boolean exists(UUID levelId);
    Optional<LevelView> findById(UUID levelId);
    Map<UUID, LevelView> findAllByIds(Collection<UUID> levelIds);
}

public interface PokemonDirectory {
    Optional<PokemonView> findById(int bossId);
    Map<Integer, PokemonView> findAllByIds(Collection<Integer> bossIds);
}
```

El mapeo entidad→view (o record del catálogo→view) vive en los **adapters**
(`GymDirectoryAdapter`, `LevelDirectoryAdapter`, `PokemonDirectoryAdapter`, `@Component` en
`raid/adapter`), de modo que `raid/port` queda libre de tipos ajenos y los adapters son la
única capa que conoce `GymJpaRepository`, `LevelJpaRepository` y `PokemonRepository`.
`RaidService` sustituye los repositorios por los tres puertos; los puntos de uso se traducen
1:1 (`existsById` → `exists`, `findAllById` → `findAllByIds`, `findById` → `findById`).
`PokemonDirectory` usa el vocabulario de `raid` (`int bossId`, clave `Integer`) y el adapter
hace la conversión a `Long` que exige `PokemonRepository`.

- *Por qué puertos en el consumidor*: regla del skill (puertos de salida en la capa de
  aplicación, modelando capacidades — "directorio de gimnasios/niveles", no "repositorio JPA").
  `RaidService` queda testeable con mocks de sus propias abstracciones.
- *Por qué los adapters viven en `raid` y no en `gym`/`level`*: si un adapter de `raid` viviera
  en la feature `gym` implementando el puerto, `gym` pasaría a importar de `raid` —
  acoplamiento invertido que `gym` hoy no tiene. Así, el import cruzado `raid → gym.repository`
  queda **confinado a una clase adapter explícita** y el servicio solo ve puertos. La
  dependencia raid→gym existe hoy; el refactor la hace explícita, aislada y testeable, sin
  crear dependencias nuevas.
- *Alternativas descartadas*: (a) interfaces provider-side en `gym`/`level` espejo de
  `PokemonRepository` — ceremonia redundante sobre repos Spring Data que ya son interfaces;
  (b) inyectar `GymService`/`LevelService` — devolverían entidades, harían falta métodos
  batch/existence nuevos y el acoplamiento seguiría a nivel de servicio; (c) no hacer nada —
  es el hallazgo que motivó este change; (d) puertos devolviendo entidades ajenas (`Gym`,
  `Level`) — dejaba tipos de otras features en la firma de `RaidService` y rompía la simetría
  entre los tres catálogos.
- *Simetría y residuo aceptado (N2)*: con `PokemonDirectory` incluido, `RaidService` depende
  de `raid.port.*` para **resolver** todo dato externo. Quedan como residuo aceptado los tipos
  de **ensamblado de respuesta**: `GymResponse`, `LevelResponse` y `GpsCoordinates` se siguen
  importando en `RaidService` (helpers `gymResponse`/`levelResponse`) y `RaidResponse` sigue
  embebiendo `GymResponse`/`LevelResponse`. Es reutilización de contrato de API (misma forma
  JSON que consume el frontend), no acoplamiento de infraestructura; eliminarlo exigiría
  duplicar las formas de respuesta en views de `raid` con riesgo de desincronización (nivel
  N3 descartado). Si en el futuro el proyecto introduce Modulith, los puertos de `raid/port`
  son el punto natural para pasar a named interfaces.

### D3. Búsqueda en lote de Pokémon: método `findAllByIds` en `PokemonRepository`, implementación de una pasada

Nuevo método en la interfaz `pokemon.repository.PokemonRepository`:

```java
Map<Long, PokemonInfoRecord> findAllByIds(Collection<Long> ids);
```

`PokemonRepositoryImpl` lo implementa con **una sola pasada** sobre
`dataLoader.getPokemons()` filtrando por el conjunto de ids y coleccionando en un `Map`.
`RaidService.pokemonCatalog(raids)` pasa a ser una llamada a este método (devolviendo
`Map<Integer, PokemonInfoRecord>` o el map tal cual con clave `Long`, ajustando el
cast actual de `bossId`).

- *Coste*: O(n) una vez por llamada a `listActive()` (n = tamaño del catálogo, ~1000+),
  frente a O(n·k) actual (k = bosses distintos por página, ≤ tope de página). Suficiente para
  el caso de uso; el catálogo se sirve en memoria y se refresca poco.
- *Alternativa del informe (Map persistente en el loader)* descartada aquí: el loader
  reemplaza su `volatile List` de forma atómica en cada refresco asíncrono; un campo `Map`
  paralelo podría observarse desincronizado de la lista (tearing) salvo que se encapsule
  ambos en un snapshot inmutable único — cambio mayor en `PokemonDataLoader` con riesgo de
  concurrencia por una ganancia que la pasada única ya cubre. Queda como optimización
  futura si se mide necesidad.
- *Semántica del contrato*: ids ausentes simplemente no aparecen en el map (coherente con el
  `ifPresent` actual); ids duplicados en la entrada son irrelevantes (map por clave).

### D4. Sin cambios de esquema, transacciones ni eventos

Los puertos delegan en los mismos repositorios dentro de la misma transacción del servicio
(semántica idéntica a hoy). La publicación de eventos post-commit (`RaidEventListener`) y la
retención 24 h no se tocan.

## Risks / Trade-offs

- [El acoplamiento raid→gym/level no desaparece, queda confinado a los adapters] →
  Aceptado: es el mismo grafo de dependencias de hoy, pero explícito y aislado; los tests de
  `RaidService` ya no mockean infraestructura ajena. Documentado en D2 como evolución futura
  (Modulith) si el backend crece.
- [Los tests existentes mockean `GymJpaRepository`/`LevelJpaRepository` y construyen
  `RaidCreateRequest`] → Actualizar `RaidServiceTest` (mocks de puertos + commands) y
  revisar `RaidControllerTest`. Las aserciones de comportamiento no cambian; la suite
  completa (127 tests) debe seguir verde como criterio de aceptación.
- [`findAllByIds` introduce un método nuevo en una interfaz pública del feature pokemon] →
  Sin impacto externo (no es API REST); `PokemonService` no lo usa. Tests dedicated para el
  nuevo método en los tests del repositorio.
- [Doble mapeo request→command añade una clase y código de mapeo] → Coste mínimo y
  estándar en hexagonal; el mapeo es campo a campo (record → record).

## Migration Plan

1. Un único PR de refactor interno, sin cambios de API ni de base de datos.
2. Criterio de aceptación: `mvn test` verde (suite actual + tests nuevos de `findAllByIds`
   y de los puertos), sin tocar aserciones de comportamiento existentes.
3. Rollback: `git revert` del commit; no hay estado persistente ni contrato nuevo que
   migrar.
