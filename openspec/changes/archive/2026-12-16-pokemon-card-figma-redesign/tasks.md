# Tasks

## 1. Backend: tipos y URLs de sprites

- [x] 1.1 Generar `pokemon-types.json` desde PokeAPI (mapeo `id→tipos`, 1351 registros) y empaquetarlo en `backend/src/main/resources`; verificar con un script que el JSON cubre todos los ids del catálogo y que el id 1 tiene `["grass", "poison"]`
- [x] 1.2 Cambiar `SPRITES_BASE_URL` en `PokemonDataLoader` a `.../other/official-artwork/` y componer el shiny bajo `.../official-artwork/shiny/`; verificar con los tests del loader que las URLs derivadas apuntan a la nueva base
- [x] 1.3 Añadir `types` al modelo (`PokemonInfoRecord`, `PokemonSummary`, `PokemonResponse`) y combinar el mapa estático en `PokemonDataLoader` al cargar el catálogo; verificar con tests de `PokemonController`/`PokemonService` que lista y detalle incluyen `types`
- [x] 1.4 Regenerar el snapshot `pokemons.json` con tipos y las nuevas URLs de sprite (normal y shiny official-artwork); verificar que el snapshot parsea y que el fallback del loader devuelve tipos sin PokeAPI
- [x] 1.5 Ejecutar `mvn test` en `backend/` y confirmar que toda la suite pasa

## 2. Frontend: assets de tipos

- [x] 2.1 Partir `tipos.svg` en 18 SVGs individuales (`frontend/src/app/assets/type-icons/<tipo>.svg`) usando el orden confirmado (water, dragon, electric, fairy, ghost, fire, ice, grass, bug, fighting, normal, dark, steel, rock, psychic, ground, poison, flying); verificar renderizando cada uno y comprobando que el fill coincide con el color esperado
- [x] 2.2 Crear el mapa `tipo→color` en el frontend (a partir de los fills de los iconos) con tipos para los 18 tipos; verificar con un test unitario simple que los dos tipos usados en la card (grass/poison) tienen color definido

## 3. Frontend: card del jefe

- [x] 3.1 Añadir `types` a `models/pokemon.ts` (`Pokemon` y `PokemonSummary`)
- [x] 3.2 Rediseñar la card `.boss` en `gym.component.ts` según el diseño de Figma: número de Pokédex (`N°001`, id con cero a la izquierda de 3 dígitos), nombre, pills de tipos con icono+color, panel lateral con color del tipo, marca de agua y sprite official-artwork; sin icono de corazón; mantener los toggles Shiny/Oscuro y el estado vacío; verificar visualmente en el navegador con un jefe seleccionado (Bulbasaur) y comprobando que no aparece corazón
- [x] 3.3 Añadir fallback `onerror` en el sprite a la URL clásica (`sprites/pokemon/{id}.png`) si la official-artwork no carga; verificar simulando un id sin artwork
- [x] 3.4 Actualizar `gym.component.spec.ts` (y `pokemon-search.component.spec.ts` si procede) para los nuevos campos y la card; verificar con `ng test` en verde
- [x] 3.5 Verificar manualmente en ambos temas (claro/oscuro) que la card es legible: tinte de fondo, texto de pills y marca de agua

## 4. Verificación integral

- [x] 4.1 Levantar backend+frontend y comprobar end-to-end: seleccionar Bulbasaur y confirmar que la card muestra `N°001`, tipos grass/poison con sus iconos y el artwork oficial; activar Shiny y confirmar el artwork shiny (pedir al usuario usuario y contraseña de pruebas de Keycloak para autenticarse)
- [x] 4.2 Comprobar que el texto generado y copiado no cambian respecto a antes (mismo formato con y sin shiny/oscuro)