# Proposal

## Why

El refresco asíncrono del catálogo de Pokémon desde PokeAPI (change `speed-up-pokemon-catalog-loading`) no llega a ningún consumidor: `PokemonRepositoryImpl` captura la referencia de la lista del catálogo una única vez en su constructor, mientras que `PokemonDataLoader` la reemplaza de forma atómica (campo `volatile`) al refrescar. Todas las lecturas del catálogo pasan por este repositorio (búsqueda y detalle en `PokemonService`, sprites del jefe en `RaidService`), de modo que la aplicación sirve el snapshot empaquetado indefinidamente y el log «Catálogo de Pokémon refrescado desde PokeAPI» informa de un éxito que nadie consume. Esto viola el scenario «Refresco asíncrono desde la PokeAPI» de la spec `pokemon-service`, que promete que «el endpoint devuelve ese catálogo». El hallazgo surgió de la revisión del punto 10 del informe de revisión consolidado (2026-12-16): el punto en sí (escaneo O(n) del catálogo) se juzgó sin cuello real, pero la verificación destapó este bug latente.

## What Changes

- `PokemonRepositoryImpl` guardará una referencia a `PokemonDataLoader` y leerá el catálogo vigente en cada operación (`dataLoader.getPokemons()`, lectura del campo `volatile`), en lugar de capturar la lista en el constructor. Aplica a los tres métodos de lectura (`findAll`, `findAllBySearch`, `findById`), los tres sirven hoy datos obsoletos tras el refresco.
- Sin otros cambios de comportamiento: `findById` mantiene su escaneo O(n) — la micro-optimización del punto 10 del informe queda explícitamente fuera de alcance (despreciable a esta escala).
- Tests: escenario de refresco en `PokemonRepositoryImplTest` (el loader reemplaza el catálogo y el repositorio sirve el nuevo). El escenario falla con la implementación actual y pasa con el arreglo: red–verde.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `pokemon-service`: se añade el requisito «Propagación del catálogo refrescado», que hace normativo lo que el scenario «Refresco asíncrono desde la PokeAPI» ya prometía: el catálogo refrescado SHALL ser servido a todos sus consumidores (búsqueda, detalle y resolución de sprites de raids) sin requerir el reinicio de la aplicación. La ambigüedad del texto actual («SHALL refrescarlo de forma asíncrona» sin afirmar que se sirve) es lo que permitió el bug; los requisitos y scenarios existentes se conservan tal cual.

## Impact

- `backend/src/main/java/com/raids/pkmn/pokemon/repository/PokemonRepositoryImpl.java`: guarda el loader y lee por operación.
- `backend/src/test/java/com/raids/pkmn/pokemon/repository/PokemonRepositoryImplTest.java`: nuevo scenario de refresco.
- Sin impacto en API, frontend, base de datos ni configuración. `RaidServiceTest` no se ve afectado (mockea `PokemonRepository`).