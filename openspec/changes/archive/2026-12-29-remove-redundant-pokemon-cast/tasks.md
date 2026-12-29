# Tasks

## 1. Cast redundante en la búsqueda de Pokémon

- [x] 1.1 Quitar el cast `as Pokemon` de la emisión de `selectedPokemon` en
      `frontend/src/app/features/pokemons/pokemon-search/pokemon-search.component.ts`
      (el `httpResource<Pokemon>` ya tipa `value()` bajo la guarda `hasValue()`).
      Verificar que el typecheck pasa (`pnpm build` en `frontend/`) y que los
      tests de `pokemon-search.component.spec.ts` siguen en verde
      (`pnpm test` filtrando por ese spec), y dejar `pnpm format` y `pnpm lint`
      en verde.
