# pokemon-service Specification

## Purpose

Exponer una API REST para consultar el catálogo de Pokémon y el detalle de cada uno (incluyendo sus sprites), para que el frontend pueda seleccionar el jefe de la raid.

## Requirements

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
- **THEN** cada elemento incluye su id, su nombre y la URL del sprite normal

#### Scenario: Resultado de búsqueda vacío
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons?search=xxxxnoexiste`
- **THEN** la respuesta es HTTP 200 con una lista vacía y totalElements igual a 0

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/pokemons`
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Obtener detalle de un Pokémon
El sistema SHALL exponer un endpoint GET que devuelva el detalle de un Pokémon por su ID, incluyendo sus sprites normal y shiny.

#### Scenario: Obtener Pokémon existente
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/1`
- **THEN** la respuesta es HTTP 200 con el detalle del Pokémon: id, nombre y sprites `front_default` y `front_shiny`

#### Scenario: Pokémon no encontrado
- **WHEN** un usuario autenticado realiza GET `/api/v1/pokemons/999999` y no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo

### Requirement: Catálogo de Pokémon disponible al inicio
El sistema SHALL exponer un catálogo de Pokémon disponible al arrancar la aplicación, sin depender de servicios externos en tiempo de ejecución.

#### Scenario: Lista de Pokémon disponible al inicio
- **WHEN** la aplicación arranca
- **THEN** el endpoint `/api/v1/pokemons` devuelve una lista no vacía de Pokémon