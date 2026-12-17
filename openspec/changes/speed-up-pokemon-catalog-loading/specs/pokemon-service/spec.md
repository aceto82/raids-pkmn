## MODIFIED Requirements

### Requirement: Catálogo de Pokémon desde PokeAPI
El sistema SHALL cargar el catálogo de Pokémon al arrancar la aplicación desde el snapshot empaquetado, sin depender de la red en el camino crítico del arranque, y SHALL refrescarlo de forma asíncrona desde la PokeAPI (`/api/v2/pokemon`) después del arranque, incluyendo el Pokédex completo que la API devuelve (identificador numérico y nombre). El sistema SHALL derivar las URLs de los sprites (normal y shiny) determinísticamente a partir del identificador.

#### Scenario: Catálogo completo al arrancar
- **WHEN** la aplicación arranca
- **THEN** el endpoint `/api/v1/pokemons` devuelve un catálogo no vacío obtenido del snapshot empaquetado, sin esperar a la PokeAPI

#### Scenario: Sprites válidos derivados del id
- **WHEN** un usuario autenticado consulta la lista o el detalle de un Pokémon del catálogo
- **THEN** las URLs `front_default` y `front_shiny` apuntan a rutas existentes del repositorio de sprites de PokeAPI y corresponden al identificador del Pokémon

#### Scenario: Fallback cuando PokeAPI no está disponible
- **WHEN** la aplicación arranca y el refresco asíncrono desde la PokeAPI falla (API no disponible, lentitud o catálogo vacío)
- **THEN** el sistema conserva el catálogo del snapshot empaquetado y el endpoint `/api/v1/pokemons` sigue devolviendo una lista no vacía sin fallar

#### Scenario: Refresco asíncrono desde la PokeAPI
- **WHEN** la aplicación ha arrancado y la PokeAPI está disponible
- **THEN** el catálogo en memoria se actualiza de forma atómica con el Pokédex completo obtenido de la PokeAPI y el endpoint devuelve ese catálogo

#### Scenario: Búsqueda y detalle sin cambios
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=<texto>` o GET `/api/v1/pokemons/{id}`
- **THEN** la respuesta mantiene el comportamiento actual: filtrado por nombre sin distinguir mayúsculas y detalle con sprites, con 404 para identificadores inexistentes
