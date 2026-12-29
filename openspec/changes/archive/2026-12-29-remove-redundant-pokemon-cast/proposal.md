# Proposal

## Why

En `pokemon-search.component.ts` el detalle se emite con
`this.detailResource.value() as Pokemon`, pero `detailResource` ya es
`httpResource<Pokemon>` y se lee bajo la guarda `hasValue()`: el cast es
redundante y viola la convención del proyecto de no usar casts `as`
innecesarios cuando `httpResource<T>` ya tipa la respuesta. Es el único de
los 19 casts `as` de producción que no tiene justificación de frontera ni
workaround de inferencia.

## What Changes

- Quitar el cast `as Pokemon` en la emisión de `selectedPokemon` de
  `pokemon-search.component.ts`. Sin cambios de comportamiento: el valor
  emitido es el mismo y el contrato `output<Pokemon | null>()` no se altera.
- Verificar con typecheck y los tests existentes de
  `pokemon-search.component.spec.ts`.

## Capabilities

### New Capabilities

<!-- Ninguna: refactor puro sin cambio de comportamiento. -->

### Modified Capabilities

<!-- Ninguna: no cambia ningún requirement de spec. El change declara
     `skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- Archivo afectado: `frontend/src/app/features/pokemons/pokemon-search/pokemon-search.component.ts` (una línea).
- Sin cambios de API, backend ni de comportamiento observable.
