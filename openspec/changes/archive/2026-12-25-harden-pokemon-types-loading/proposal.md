# Proposal

## Why

Dos sub-hallazgos del informe de revisión backend de 2026-12-23 (P2 #10) quedaron fuera del change `periodic-pokemon-catalog-refresh`: (1) `typesById` en `PokemonDataLoader` no es `volatile` a diferencia de `pokemons`, por lo que su visibilidad entre hilos depende del orden actual de inicialización en lugar de una garantía explícita; (2) `loadTypesById` solo captura `IOException`, así que una clave no numérica en `pokemon-types.json` lanza `NumberFormatException` y tumba el arranque, justo lo que el manejo de errores del método pretende evitar.

## What Changes

- `typesById` pasa a ser `volatile` en `PokemonDataLoader`, igual que `pokemons`, para que cualquier escritura futura sea visible de forma atómica entre el hilo de arranque y los hilos de refresco.
- `loadTypesById` tolera claves no numéricas del recurso de tipos: las descarta con un warning y conserva las claves válidas (en vez de propagar `NumberFormatException` o descartar todo el mapa). El arranque sigue sin fallar por un recurso de tipos defectuoso.
- Tests unitarios para ambas garantías. Sin cambios de API REST, configuración ni comportamiento observable salvo la robustez del arranque.

## Capabilities

### New Capabilities

<!-- Ninguna: endurece un comportamiento ya cubierto por la capacidad existente. -->

### Modified Capabilities

- `pokemon-service`: el requisito "Tipos de Pokémon desde mapeo estático" se endurece: el mapeo se lee de forma segura entre hilos y el arranque no falla por claves no numéricas en el recurso de tipos.

## Impact

- Código: `pokemon/adapter/out/catalog/PokemonDataLoader` (campo `typesById` y `loadTypesById`).
- Tests: `PokemonDataLoaderTest` (claves inválidas toleradas, arranque sin fallar).
- Sin dependencias nuevas ni cambios de frontend ni de base de datos.
- Fuera de alcance: refrescar el mapeo de tipos para Pokémon nuevos (decidido en la exploración de `periodic-pokemon-catalog-refresh`).
