# Tasks

## 1. Command y puertos en el feature `raid`

- [x] 1.1 Crear el record `RaidCreateCommand` en `com.raids.pkmn.raid.service` con los mismos
  campos que `RaidCreateRequest` (sin anotaciones de Bean Validation) y un método estático
  `from(RaidCreateRequest)` para el mapeo campo a campo.
  Verificación: `mvn -q compile` en `backend/` verde.
- [x] 1.2 Crear las interfaces `GymDirectory` y `LevelDirectory` en `com.raids.pkmn.raid.port`
  (`exists`, `findById`, `findAllByIds`, según design.md D2) y sus adapters `@Component` que
  delegan en `GymJpaRepository` / `LevelJpaRepository`.
  Verificación: `mvn -q compile` verde; los adapters solo delegan (sin lógica).
- [x] 1.3 Modificar `RaidService`: inyectar `GymDirectory`/`LevelDirectory` en lugar de
  `GymJpaRepository`/`LevelJpaRepository`, cambiar la firma de `create()` a
  `create(RaidCreateCommand, String)` y traducir los tres puntos de uso (`exists`,
  `findAllByIds`, `findById`) según design.md D2. Actualizar `RaidServiceTest`: mocks de los
  puertos en lugar de los repos JPA y construcción de `RaidCreateCommand`.
  Verificación: `mvn test -Dtest=RaidServiceTest` verde y `grep` confirma que `RaidService.java`
  ya no importa `gym.repository`, `level.repository` ni `raid.web`.

## 2. Mapeo en el controller

- [x] 2.1 Modificar `RaidController.create()` para mapear `RaidCreateRequest` →
  `RaidCreateCommand` (vía `RaidCreateCommand.from`) y llamar al servicio con el command;
  actualizar `RaidControllerTest` si stubbea el servicio con la firma anterior.
  Verificación: `mvn test -Dtest=RaidControllerTest` verde; la respuesta 201 y los errores 400/401
  de los tests existentes sin cambiar aserciones.

## 3. Búsqueda en lote de Pokémon (punto 9)

- [x] 3.1 Añadir `Map<Long, PokemonInfoRecord> findAllByIds(Collection<Long> ids)` a la interfaz
  `PokemonRepository` e implementarla en `PokemonRepositoryImpl` con una sola pasada sobre
  `dataLoader.getPokemons()` (ids ausentes no aparecen en el map), según design.md D3.
  Verificación: tests dedicated del repositorio (ids existentes, mezcla con ids ausentes,
  colección vacía) verdes con `mvn test`.
- [x] 3.2 Sustituir el bucle `findById` por `bossId` en `RaidService.pokemonCatalog` por una
  única llamada a `findAllByIds` (ajustando el tipado de claves `Long`/`int` de `bossId`);
  actualizar los tests que mockeen `PokemonRepository`.
  Verificación: `mvn test -Dtest=RaidServiceTest` verde; `grep` confirma que ya no existe el
  bucle de `findById` por `bossId` en `RaidService`.

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa del backend y confirmar que no hay regresiones de
  comportamiento (API, SSE, límites 20/usuario, confirmaciones).
  Verificación: `mvn test` en `backend/` verde (127 tests existentes + los nuevos, 0 fallos).
- [x] 4.2 Smoke manual del flujo de creación/listado de raids contra el backend en ejecución
  (pedir al usuario las credenciales de prueba; no usar credenciales del repositorio).
  Verificación: crear una raid (201), listarla en activas con sus datos de gym/nivel/jefe,
  confirmar asistencia y ver el evento SSE; sin cambios frente al comportamiento documentado
  en la spec `raid-service`.

## 5. Simetría N2: views propias de `raid` y `PokemonDirectory`

- [x] 5.1 Crear las views `GymView`, `LevelView` y `PokemonView` en `raid/port`; añadir la
  interfaz `PokemonDirectory` (`findById(int)`, `findAllByIds(Collection<Integer>)`); cambiar
  `GymDirectory`/`LevelDirectory` para devolver views; actualizar `GymDirectoryAdapter` /
  `LevelDirectoryAdapter` con el mapeo entidad→view y crear `PokemonDirectoryAdapter` sobre
  `PokemonRepository` (conversión int→Long y sprites). Tests dedicated de los tres adapters
  (delegación + mapeo de campos, ids ausentes, sprites nulos).
  Verificación: `mvn test -Dtest='*DirectoryAdapterTest'` verde.
- [x] 5.2 Modificar `RaidService`: inyectar `PokemonDirectory` en lugar de `PokemonRepository`,
  usar las views en `listActive`, `toResponse` y los helpers `gymResponse`/`levelResponse`/
  `pokemonSprites`/`pokemonCatalog`; eliminar los imports `pokemon.repository.PokemonRepository`,
  `pokemon.model.PokemonInfoRecord`, `gym.entity.Gym` y `level.entity.Level`. Actualizar
  `RaidServiceTest` (mock de `PokemonDirectory`, helpers de views).
  Verificación: `mvn test -Dtest=RaidServiceTest` verde y `grep` confirma que `RaidService.java`
  ya no importa tipos de `pokemon.repository`, `pokemon.model`, `gym.entity` ni `level.entity`.
- [x] 5.3 Reejecutar la suite completa tras la ampliación N2.
  Verificación: `mvn test` en `backend/` verde (131+ tests, 0 fallos).
