# Tasks

## 1. Page compartido (gym)

- [x] 1.1 Crear `com.raids.pkmn.shared.pagination.Page<T>` (record con `content, page, size, totalElements, totalPages` y factory estática `of(...)` sin tipos de Spring Data) y verificar que compila con `./mvnw -q compile` en `backend/`
- [x] 1.2 Migrar gym a `Page`: puerto `GymRepository`, `GymReadService`, `GymController`, `GymResponseAssembler`, `GymRepositoryAdapter` (traducción vía `Page.of`) y tests `GymReadServiceTest`/`GymRepositoryAdapterTest`; verificar que `./mvnw test -Dtest='Gym*Test'` pasa
- [x] 1.3 Eliminar `gym/application/GymPage.java` y verificar que `grep -rn GymPage backend/src` no devuelve resultados

## 2. Page compartido (pokemon)

- [x] 2.1 Migrar pokemon a `Page`: puerto `PokemonCatalog`, `PokemonReadService`, `PokemonController`, `PokemonResponseAssembler` y `PokemonCatalogAdapter` (conservando su cálculo propio de `totalPages` en memoria, traducido vía `Page.of`); verificar que `./mvnw test -Dtest='Pokemon*Test'` pasa
- [x] 2.2 Eliminar `pokemon/application/port/out/PokemonPage.java` y verificar que `grep -rn PokemonPage backend/src` no devuelve resultados

## 3. Page compartido (raid)

- [x] 3.1 Migrar raid a `Page`: puerto `RaidRepository`, `RaidReadService`, `RaidController`, `RaidResponseAssembler` y `RaidRepositoryAdapter` (ambas construcciones vía `Page.of`); verificar que `./mvnw test -Dtest='Raid*Test'` pasa
- [x] 3.2 Eliminar `raid/application/port/out/RaidPage.java` y verificar que `grep -rn RaidPage backend/src` no devuelve resultados

## 4. Parseo de tipos del jefe en el dominio

- [x] 4.1 Cambiar `Raid.getBossTypes()` para devolver `List<String>` parseando el CSV (nulo/blanco → lista vacía, recorte de espacios, descarte de elementos vacíos) y eliminar el accessor que devolvía el `String`; verificar que `./mvnw test -Dtest=RaidTest` pasa tras actualizar sus asserts a la lista
- [x] 4.2 Eliminar `splitTypes` de `RaidReadService` y `RaidWriteService` (usando `raid.getBossTypes()`) y verificar que `grep -rn splitTypes backend/src` no devuelve resultados y `./mvnw test -Dtest='Raid*ServiceTest,RaidTest'` pasa
- [x] 4.3 Actualizar el assert de CSV crudo en `RaidRepositoryTest` a la lista descompuesta y verificar que `./mvnw test -Dtest=RaidRepositoryTest` pasa

## 5. Verificación integral

- [x] 5.1 Ejecutar la suite completa del backend (`./mvnw test` en `backend/`) y verificar que queda en verde sin tests omitidos ni fallidos
- [x] 5.2 Ejecutar `openspec validate deduplicate-pagination-and-boss-types` y verificar que el cambio valida
