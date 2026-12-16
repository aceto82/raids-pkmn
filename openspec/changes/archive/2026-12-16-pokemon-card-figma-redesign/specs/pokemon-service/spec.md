# Spec Delta

## MODIFIED Requirements

### Requirement: Listar Pokémon paginados y buscables
El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de Pokémon, con filtrado opcional por nombre.

#### Scenario: Listar todos los Pokémon
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con una lista paginada de Pokémon y metadatos de paginación (totalElements, totalPages, pageNumber, pageSize)

#### Scenario: Buscar Pokémon por nombre
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=charizard&page=0&size=20`
- **THEN** la respuesta contiene únicamente Pokémon cuyo nombre contiene "charizard", sin distinguir mayúsculas de minúsculas

#### Scenario: Cada Pokémon de la lista incluye sprite
- **WHEN** un usuario autenticado consulta la lista de Pokémon
- **THEN** cada elemento incluye su id, su nombre, sus tipos y la URL del sprite normal (ilustración oficial)

#### Scenario: Resultado de búsqueda vacío
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=xxxxnoexiste`
- **THEN** la respuesta es HTTP 200 con una lista vacía y totalElements igual a 0

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/pokemons`
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Obtener detalle de un Pokémon
El sistema SHALL exponer un endpoint GET que devuelva el detalle de un Pokémon por su ID, incluyendo sus tipos y sus sprites normal y shiny derivados de las ilustraciones oficiales.

#### Scenario: Obtener Pokémon existente
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/1`
- **THEN** la respuesta es HTTP 200 con el detalle del Pokémon: id, nombre, tipos y sprites `front_default` y `front_shiny` apuntando a las ilustraciones oficiales (`other/official-artwork/` y `other/official-artwork/shiny/`)

#### Scenario: Pokémon no encontrado
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/999999` y no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

## ADDED Requirements

### Requirement: Tipos de Pokémon desde mapeo estático
El sistema SHALL incorporar los tipos de cada Pokémon a partir de un mapeo estático `id→tipos` empaquetado como recurso de la aplicación y SHALL incluirlos en las respuestas de lista y detalle. El snapshot de fallback empaquetado SHALL incluir igualmente los tipos.

#### Scenario: Tipos en el detalle
- **WHEN** un usuario autenticado consulta GET `/api/v1/pokemons/1`
- **THEN** la respuesta incluye los tipos de Bulbasaur como lista de cadenas (`grass` y `poison`)

#### Scenario: Fallback sin PokeAPI incluye tipos
- **WHEN** la aplicación arranca sin PokeAPI disponible y se consulta la lista o el detalle de un Pokémon
- **THEN** las respuestas incluyen los tipos desde el snapshot empaquetado, sin fallar el arranque