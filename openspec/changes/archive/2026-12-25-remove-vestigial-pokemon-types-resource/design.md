# Design

## Context

Ver `proposal.md` — Why. Estado tras `refresh-pokemon-types-from-pokeapi`:

- `PokemonDataLoader.load()` hace `this.typesById = loadTypesById()` y luego `this.pokemons = loadSnapshot()`. El refresco construye un mapa local desde `/type/*` y asigna `this.typesById = fetchedTypes` junto con `this.pokemons`, pero `typesById` ya no tiene ningún lector: `toPokemonInfo` recibe el mapa como parámetro.
- `loadSnapshot()` mapea `SnapshotPokemon.types()` (campo `types` embebido en `pokemons.json`), así que los tipos del arranque nunca dependieron de `pokemon-types.json`.
- `PokemonProperties.Data` lleva `typesResource` y `application.yml` define `pokemon.data.types-resource`.

## Goals / Non-Goals

**Goals:**

- Eliminar toda la carga de tipos estáticos sin cambiar el comportamiento observable (arranque sin red y refresco intactos).
- Dejar la spec describiendo la fuente real de los tipos del arranque.

**Non-Goals:**

- Cambios en el refresco por `/type/*`, en la API REST ni en el frontend.
- Regenerar ni modificar `pokemons.json`.

## Decisions

### D1. Eliminar también el campo `typesById`

El campo solo se asigna, nunca se lee. Conservarlo sería mantener estado muerto con documentación que sugiere un papel que ya no tiene. Alternativa descartada: conservarlo como "último mapa refrescado" por si un futuro lector lo necesita — YAGNI; si aparece, se reintroduce con un propósito.

### D2. `Data` queda con un solo componente

`PokemonProperties.Data` pasa a `record Data(String resource)`. Se descartó eliminar el record entero y mover `resource` a otro nivel de configuración: el record documenta la familia `pokemon.data.*` y el cambio mínimo es quitar el componente.

### D3. El test de tolerancia se elimina, no se reescribe

`loadToleratesNonNumericTypeKeysAndKeepsValidOnes` ejercitaba la tolerancia de claves no numéricas de `loadTypesById()`, que desaparece. Su cobertura de arranque sin red ya la da `loadsSnapshotAtStartupWithoutNetworkCalls`. Reescribirla contra otro comportamiento sería inventar un requisito.

## Risks / Trade-offs

- [Una referencia residual a `typesResource`/`pokemon-types.json` rompe la compilación o el arranque] → Mitigado por el compilador (records, constructor de tests) y por verificar con `grep` + suite completa antes de cerrar.
- [El delta MODIFIED omita un escenario que el spec principal conserva] → El delta incluye el requisito completo con sus 5 escenarios supervivientes; la verificación de sync compara requisito por requisito.

## Migration Plan

Sin migración de datos: todo es en memoria y configuración. Rollback: revertir el commit restaura recurso, carga y configuración sin efectos persistentes.

## Open Questions

Ninguna.
