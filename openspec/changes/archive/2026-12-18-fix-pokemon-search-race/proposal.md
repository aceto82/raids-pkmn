# Proposal

## Why

El punto 5 de "Hallazgos importantes — Frontend" del informe de revisión consolidada (`revisiones/2026-12-16-informe-revision-consolidado.md`) sigue vigente en `pokemon-search.component.ts`: la búsqueda de Pokémon tiene una race condition (responses fuera de orden pueden sobrescribirse) y las suscripciones RxJS nunca se desuscriben. Además, el punto 17 del mismo informe señala un `@Input() disabled` muerto en el mismo componente, verificado como no utilizado por ningún llamador (`gym.component.html` lo usa sin `[disabled]`).

## What Changes

- Reformular la búsqueda de `PokemonSearchComponent` para que solo la última consulta cuente: `switchMap` hacia `searchPokemons` con `catchError` dentro, en lugar del `subscribe` anidado actual.
- Desuscribir las suscripciones al destruir el componente (`takeUntilDestroyed`), incluyendo la de `getPokemon` en `onOptionSelected`, que hoy también queda huérfana.
- Eliminar el setter/getter `@Input() disabled` muerto (punto 17 del informe).
- Agregar tests que cubran la race condition (respuesta vieja no sobrescribe a la nueva) y el desuscribe.

No hay breaking changes: la API pública del componente (`selectedPokemon` output, comportamiento de búsqueda y selección) se mantiene; solo se elimina un input que nadie usa.

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `frontend`: nuevo requirement sobre consistencia de la búsqueda de Pokémon — los resultados mostrados SHALL corresponder a la última consulta enviada, y el componente SHALL liberar sus suscripciones al destruirse. La eliminación del `@Input` muerto es un detalle de implementación sin cambio de comportamiento observable.

## Impact

- **Código**: `frontend/src/app/component/pokemon-search/pokemon-search.component.ts` (único consumidor: `gym.component.html`, sin cambios necesarios).
- **Tests**: `pokemon-search.component.spec.ts` (agregar cobertura de race condition y desuscripción; los 3 tests existentes deben seguir pasando).
- **APIs/dependencias**: sin cambios. No se agregan dependencias npm.