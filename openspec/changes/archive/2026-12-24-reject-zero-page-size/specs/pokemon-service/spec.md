# Spec Delta

## MODIFIED Requirements

### Requirement: Listar Pokémon paginados y buscables

El sistema SHALL exponer un endpoint GET que devuelva una lista paginada de Pokémon, con filtrado opcional por nombre. El tamaño de página SHALL tener un tope máximo de 100 elementos: un `size` mayor se recorta al tope y la respuesta refleja el tamaño efectivo. Los parámetros de paginación inválidos (`page` negativo o `size` menor que 1) SHALL rechazarse con HTTP 400 y un mensaje de error descriptivo.

#### Scenario: Listar todos los Pokémon
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?page=0&size=20`
- **THEN** la respuesta es HTTP 200 con una lista paginada de Pokémon y metadatos de paginación (totalElements, totalPages, pageNumber, pageSize)

#### Scenario: Buscar Pokémon por nombre
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=charizard&page=0&size=20`
- **THEN** la respuesta contiene únicamente Pokémon cuyo nombre contiene "charizard", sin distinguir mayúsculas ni minúsculas

#### Scenario: Cada Pokémon de la lista incluye sprite
- **WHEN** un usuario autenticado consulta la lista de Pokémon
- **THEN** cada elemento incluye su id, su nombre, sus tipos y la URL del sprite normal (ilustración oficial)

#### Scenario: Resultado de búsqueda vacío
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=xxxxnoexiste`
- **THEN** la respuesta es HTTP 200 con una lista vacía y totalElements igual a 0

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/pokemons`
- **THEN** la respuesta es HTTP 401 Unauthorized

#### Scenario: Tamaño de página por encima del tope
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?size=1000000`
- **THEN** la respuesta es HTTP 200 con como máximo 100 elementos y los metadatos reflejan el tamaño de página efectivo (100)

#### Scenario: Parámetros de paginación inválidos
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?page=-1` o GET `/api/v1/pokemons?size=-5` o GET `/api/v1/pokemons?size=0`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición no se procesa
