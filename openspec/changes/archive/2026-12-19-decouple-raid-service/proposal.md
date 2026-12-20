# Proposal

## Why

`RaidService` (feature `raid`) es la única pieza del backend que rompe las fronteras
feature-based que sigue el resto del código (informe de revisión 2026-12-18, punto 1):
inyecta `GymJpaRepository` y `LevelJpaRepository` de otras features directamente y su
`create()` recibe el DTO web `RaidCreateRequest` como parámetro, invirtiendo el layering
(service → web). Además, la resolución del catálogo Pokémon en `listActive()` recorre
`findById` por cada `bossId` distinto sobre una lista en memoria O(n) (punto 9), innecesario
cuando la página ya se resuelve en lote para el resto de datos. Conviene acotar el acoplamiento
antes de que el backend crezca, siguiendo el precedente ya existente de `PokemonRepository`
(interfaz/puerto consumido por `raid` en vez de su implementación JPA).

## What Changes

- **Puertos de salida owned by `raid`**: nuevas interfaces `GymDirectory`, `LevelDirectory` y
  `PokemonDirectory` (existencia, búsqueda por id y búsqueda en lote) en el feature `raid`, con
  adapters finos que delegan en `GymJpaRepository` / `LevelJpaRepository` / `PokemonRepository`.
  Los puertos devuelven **views propias de `raid`** (`GymView`, `LevelView`, `PokemonView`);
  el mapeo desde los tipos ajenos vive en los adapters. `RaidService` deja de inyectar
  repositorios e interfaces ajenas y solo ve sus puertos y sus views.
- **Command propio del feature `raid`**: nuevo record `RaidCreateCommand` en la capa de aplicación
  (`raid/service`); `RaidService.create()` pasa a recibirlo y `RaidController` mapea
  `RaidCreateRequest` → `RaidCreateCommand`. El DTO web conserva Bean Validation; el servicio deja
  de importar de `raid.web`.
- **Búsqueda en lote de Pokémon (punto 9)**: nuevo método `findAllByIds` en la interfaz
  `PokemonRepository` (implementación de una sola pasada sobre el catálogo en memoria);
  `RaidService.pokemonCatalog` lo usa en vez del bucle de `findById` por `bossId`.
- **Sin cambios de comportamiento**: la API REST (cuerpos, respuestas, códigos de error), los
  eventos SSE y las reglas de negocio quedan idénticos. Refactor puro.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna. Este change es un refactor interno puro: no altera ningún requisito a nivel de
comportamiento de las capabilities existentes (`raid-service`, `gym-service`,
`niveles-service`, `pokemon-service` describen comportamiento de API/SSE/validación que se
conserva intacto). Por la regla del schema de no inventar requisitos, el change opta explícitamente
fuera de specs (`skip_specs: true` en `.openspec.yaml`).

## Impact

- **Código afectado** (solo backend):
  - `raid/service/RaidService.java`: deja de inyectar `GymJpaRepository`/`LevelJpaRepository`;
    firma de `create()` cambia a `RaidCreateCommand`; `pokemonCatalog` usa búsqueda en lote.
  - Nuevos: `raid/port/GymDirectory.java`, `raid/port/LevelDirectory.java`,
    `raid/port/PokemonDirectory.java`, las views `GymView`/`LevelView`/`PokemonView`, sus
    adapters (`raid/adapter/`) y `raid/service/RaidCreateCommand.java`.
  - `raid/web/RaidController.java`: mapeo request → command.
  - `pokemon/repository/PokemonRepository.java` + `PokemonRepositoryImpl.java`: método `findAllByIds`.
  - Tests: `RaidServiceTest` (mocks de puertos en vez de repos JPA, construcción de commands),
    `RaidControllerTest` (si mockea el servicio), y tests del repositorio de Pokémon para
    `findAllByIds`.
- **APIs**: sin cambios (contratos REST idénticos).
- **Dependencias/despliegue**: ninguna.
- **Riesgo**: bajo — el suite existente (127 tests backend, Testcontainers + H2) debe seguir
  verde sin tocar aserciones de comportamiento.
