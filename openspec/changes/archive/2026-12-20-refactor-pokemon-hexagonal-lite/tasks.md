# Tasks

## 1. Dominio y puerto de salida

- [x] 1.1 Revisar los skills de backend Java/Spring Boot, hexagonal y testing aplicables y verificar que sus buenas prácticas se aplican al refactor (leer los `SKILL.md` correspondientes antes de implementar).
- [x] 1.2 Crear `domain/Pokemon` y `domain/PokemonSprites` (records de dominio sin anotaciones de Jackson) y mover `PokemonNotFoundException` a `domain/exception/` sin cambiar su mensaje; verificar que no quedan referencias al paquete `pokemon.exception` en el árbol nuevo.
- [x] 1.3 Crear `application/port/out/PokemonPage.java` (página propia, sin `org.springframework.data.domain.*`) y `application/port/out/PokemonCatalog.java` con `findAll`, `findAllBySearch`, `findById` y `findAllByIds` devolviendo dominio; verificar que la interfaz no importa tipos de Spring Data, JPA ni web.

## 2. Adapter de salida del catálogo

- [x] 2.1 Mover `PokemonProperties` a `adapter/out/catalog/` sin cambiar su contenido y actualizar el import en `RaidsPkmnApplication`; verificar que `application.yml` no cambia y la configuración se sigue registrando.
- [x] 2.2 Adaptar `PokemonDataLoader` para producir `domain/Pokemon`: deserializar el snapshot en records privados anidados y mapearlos a dominio, conservando el refresco asíncrono, el thread virtual y el fallback al snapshot; verificar con `PokemonDataLoaderTest` reubicado en `adapter/out/catalog/` que pasa.
- [x] 2.3 Crear `adapter/out/catalog/PokemonCatalogAdapter` desde `PokemonRepositoryImpl` (filtro case-insensitive y corte de página en memoria, traduciendo a `PokemonPage` sin `Pageable`/`PageableExecutionUtils`); verificar con el test renombrado `PokemonCatalogAdapterTest` (antes `PokemonRepositoryImplTest`) que pasa, incluida la paginación y `findAllByIds`.

## 3. Servicio de aplicación de lectura

- [x] 3.1 Crear `application/PokemonSummaryView` y `application/PokemonDetailView` (campos de sprites planos, sin tipos de dominio) y `application/PokemonReadService` con `search`, `getPokemon` (lanza `PokemonNotFoundException`), `findById` y `findAllByIds` mapeando dominio → views; verificar que el servicio no importa `Page`/`Pageable` ni tipos web.
- [x] 3.2 Reubicar y adaptar el test a `application/PokemonReadServiceTest` (mock de `PokemonCatalog`, delegación según búsqueda en blanco, excepción de detalle, mapeo a views); verificar que el test pasa.

## 4. Adapter de entrada web

- [x] 4.1 Crear los DTOs web propios en `adapter/in/web/` (`PokemonResponse`, `PokemonSummary`, `PokemonPageResponse` y `PokemonSprites` con `@JsonProperty`, sin fábricas `from(...)` desde el modelo) y `PokemonResponseAssembler` (views → DTOs, `sprites: null` cuando no hay sprites); verificar que los DTOs no dependen de `domain`.
- [x] 4.2 Reescribir `PokemonController` sobre `PokemonReadService` + assembler conservando rutas, validación, valores por defecto y tope de página; verificar con `PokemonControllerTest` reubicado en `adapter/in/web/` que pasa (incluido 400 por paginación negativa y 404 por detalle ausente).

## 5. Desacoplamiento de `raid` y limpieza

- [x] 5.1 Cambiar `raid/adapter/out/directory/PokemonDirectoryAdapter` para delegar en `PokemonReadService` en lugar de `PokemonRepository`, mapeando `PokemonDetailView` → `PokemonView` y conservando `int bossId` ↔ `Long` y las entradas sin sprites; verificar con `PokemonDirectoryAdapterTest` adaptado (mock de `PokemonReadService`) que pasa.
- [x] 5.2 Actualizar el import de `PokemonNotFoundException` en `GlobalExceptionHandler` al nuevo paquete `domain.exception`; verificar que el manejador de 404 sigue cubriendo la excepción.
- [x] 5.3 Eliminar los paquetes antiguos de `pokemon` (`data`, `model`, `repository`, `response`, `service`, `web`) y los tipos `PokemonInfoRecord`/`PokemonRepository`; verificar con `grep -rn "PokemonInfoRecord\|PokemonRepository\|com.raids.pkmn.pokemon\.\(data\|model\|repository\|response\|service\|web\)" backend/src` que no quedan referencias.

## 6. Documentación y verificación final

- [x] 6.1 Actualizar `AGENTS.md` para sacar a `pokemon` de la lista de migraciones pendientes (quedan `gym` y `level`); verificar que la nota de estructura hexagonal lite lo cita como migrado junto a `raid`.
- [x] 6.2 Ejecutar la suite completa de backend (`./mvnw test` en `backend/`) y verificar que queda en verde, incluida la cobertura de `pokemon` y de `PokemonDirectoryAdapter`.
- [x] 6.3 Verificar las reglas de dependencia con `grep`: la capa `application` de `pokemon` no importa `org.springframework.data`, `jakarta.persistence` ni tipos web, y ningún archivo fuera de `pokemon` importa `pokemon.repository`, `pokemon.model` o `pokemon.response`; verificar que ambos chequeos devuelven vacío.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
