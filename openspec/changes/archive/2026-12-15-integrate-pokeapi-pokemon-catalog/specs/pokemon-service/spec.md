# Spec Delta

## REMOVED Requirements

### Requirement: Catálogo de Pokémon disponible al inicio
**Reason**: El catálogo ya no se carga de un archivo estático empaquetado como fuente principal: ahora se obtiene de PokeAPI al arrancar, con un snapshot empaquetado como fallback. El requisito queda reemplazado por "Catálogo de Pokémon desde PokeAPI".
**Migration**: El nuevo requisito "Catálogo de Pokémon desde PokeAPI" cubre la disponibilidad del catálogo al inicio, incluyendo el comportamiento de fallback.

## ADDED Requirements

### Requirement: Catálogo de Pokémon desde PokeAPI
El sistema SHALL cargar el catálogo de Pokémon desde la PokeAPI (`/api/v2/pokemon`) al arrancar la aplicación, incluyendo el Pokédex completo que la API devuelve (identificador numérico y nombre), y SHALL derivar las URLs de los sprites (normal y shiny) determinísticamente a partir del identificador.

#### Scenario: Catálogo completo al arrancar
- **WHEN** la aplicación arranca con la PokeAPI disponible
- **THEN** el endpoint `/api/v1/pokemons` devuelve el catálogo completo de Pokémon obtenido de la PokeAPI, con una lista no vacía

#### Scenario: Sprites válidos derivados del id
- **WHEN** un usuario autenticado consulta la lista o el detalle de un Pokémon del catálogo
- **THEN** las URLs `front_default` y `front_shiny` apuntan a rutas existentes del repositorio de sprites de PokeAPI y corresponden al identificador del Pokémon

#### Scenario: Fallback cuando PokeAPI no está disponible
- **WHEN** la aplicación arranca y la PokeAPI no responde
- **THEN** el sistema carga el snapshot de Pokémon empaquetado como fallback y el endpoint `/api/v1/pokemons` devuelve una lista no vacía sin fallar el arranque

#### Scenario: Búsqueda y detalle sin cambios
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=<texto>` o GET `/api/v1/pokemons/{id}`
- **THEN** la respuesta mantiene el comportamiento actual: filtrado por nombre sin distinguir mayúsculas y detalle con sprites, con 404 para identificadores inexistentes