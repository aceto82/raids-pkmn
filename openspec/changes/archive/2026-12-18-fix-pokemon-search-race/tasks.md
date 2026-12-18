# Tasks

## 1. Fix de la búsqueda de Pokémon

- [x] 1.1 Reformular el constructor de `frontend/src/app/component/pokemon-search/pokemon-search.component.ts`: reemplazar el `subscribe` anidado a `searchPokemons` por un pipeline `switchMap((term) => searchPokemons(term).pipe(catchError(...)))` sobre `searchControl.valueChanges` (conservando `debounceTime` + `distinctUntilChanged` y la lógica de términos vacíos), y desuscribir todo con `takeUntilDestroyed` (incluida la suscripción de `getPokemon` en `onOptionSelected`). Verificación: `CHROME_BIN=/usr/bin/chromium ng test --watch=false --browsers=ChromeHeadless` compila y pasa.
- [x] 1.2 Eliminar el setter/getter `@Input() disabled` muerto del mismo componente (punto 17 del informe) y su import de `Input` si queda sin uso. Verificación: `pnpm lint` en verde y ningún llamador referencia `[disabled]` en `app-pokemon-search` (verificado: `gym.component.html` no lo usa).

## 2. Tests de la race condition y el desuscribe

- [x] 2.1 Agregar en `pokemon-search.component.spec.ts`: (a) un test de race condition con dos términos y respuestas fuera de orden (la vieja no sobrescribe a la nueva), y (b) un test de que tras destruir el componente no se actualiza estado ni se emite evento por una respuesta pendiente. Los 3 tests existentes deben seguir pasando. Verificación: suite completa en verde.

## 3. Verificación integral

- [x] 3.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y confirmar que ambos quedan en verde; ejecutar la suite de tests y confirmar que toda pasa.