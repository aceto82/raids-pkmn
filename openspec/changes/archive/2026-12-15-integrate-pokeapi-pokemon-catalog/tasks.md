# Tasks

## 1. Origen de datos PokeAPI (loader)

- [x] 1.1 Añadir a `application.properties` las propiedades `pokemon.api.base-url` (por defecto `https://pokeapi.co/api/v2`), timeouts de conexión/lectura y tamaño de página de paginación
- [x] 1.2 Reescribir `PokemonDataLoader` para consultar `GET {base-url}/pokemon` de forma paginada con `RestClient` y construir el catálogo inmutable (id numérico, nombre y sprites derivados determinísticamente del id)
- [x] 1.3 Implementar el fallback al snapshot empaquetado cuando la PokeAPI no responde: log de warning, carga del snapshot y arranque sin fallos

## 2. Snapshot de fallback

- [x] 2.1 Crear un script descartable que obtenga el Pokédex completo de la PokeAPI (list paginado + URLs de sprites con el patrón correcto) y genere el JSON en el formato actual (`id`, `name`, `spriteUrl`, `sprites.front_default`, `sprites.front_shiny`)
- [x] 2.2 Reemplazar `backend/src/main/resources/pokemons.json` por el snapshot generado (URLs de sprites válidas)

## 3. Tests

- [x] 3.1 Actualizar/añadir tests unitarios de `PokemonDataLoader`: carga paginada correcta desde la PokeAPI (mock del servidor REST) y fallback al snapshot cuando la API falla
- [x] 3.2 Verificar que los tests existentes del módulo `pokemon` (servicio, controlador) siguen pasando sin cambios

## 4. Verificación

- [x] 4.1 Arrancar el backend y comprobar que `GET /api/v1/pokemons` devuelve el catálogo completo (~1351) y que las URLs `front_default`/`front_shiny` resuelven HTTP 200
- [x] 4.2 Verificar en el frontend que la búsqueda por nombre funciona y que los sprites (normal y shiny) se muestran en el formulario
- [x] 4.3 Ejecutar la suite completa
- [x] 4.4 Arreglar el toggle shiny del formulario (scope extra aprobado): `bossSprite` no se recalculaba al activar Shiny porque leía el valor de un FormControl desde un computed; ahora se lee vía `toSignal(valueChanges)`: `mvn test` en backend y `ng test` en frontend