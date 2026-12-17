# Proposal

## Why

Los listados paginados de gimnasios y Pokémon aceptan cualquier `size` (un cliente puede pedir `size=1000000`), y el manejo de errores descansa en tres `@RestControllerAdvice` globales sin acotar que comparten un `IllegalArgumentException → 400` genérico: cualquier `IllegalArgumentException` accidental de una librería se traduce a 400 con su mensaje interno posiblemente sensible, y el 400 de raids depende implícitamente del handler de gym. Además `ErrorResponse` (DTO de error genérico) vive en el paquete de la feature gym pese a que lo usan pokemon y raid.

## What Changes

- Tope máximo de paginación (`MAX_PAGE_SIZE = 100`) en `GET /api/v1/gyms` y `GET /api/v1/pokemons`: un `size` mayor se recorta al tope (clamp, no error).
- Validación explícita de parámetros de paginación inválidos (`page`/`size` negativos): siguen respondiendo 400 con mensaje descriptivo, pero por validación propia en vez del handler genérico de `IllegalArgumentException`.
- Un único `GlobalExceptionHandler` (en un nuevo paquete `com.raids.pkmn.shared`) que sustituye a `GymExceptionHandler`, `PokemonExceptionHandler` y `RaidExceptionHandler`: traduce las tres `NotFoundException` a 404, `MethodArgumentNotValidException` y las violaciones de validación de parámetros a 400, y las excepciones de dominio de raids a 400.
- Excepciones de dominio propias para las validaciones de negocio de raids (hoy `IllegalArgumentException` genérica en `RaidService`): referencia inexistente de gimnasio/nivel, hora obligatoria y hora fuera de la ventana.
- `ErrorResponse` se mueve de `com.raids.pkmn.gym.response` a `com.raids.pkmn.shared.response`, manteniendo el shape JSON `{status, message}` (el frontend lee `error.message`; sin migración a `ProblemDetail` en este change).
- Se elimina el handler genérico `IllegalArgumentException → 400`: una `IllegalArgumentException` inesperada pasa a ser 500 (semántica correcta).
- No hay cambios de comportamiento observable para los flujos felices ni para los errores ya cubiertos por specs (404 de no encontrados, 400 de cuerpos inválidos y de horarios).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `pokemon-service`: el requirement "Listar Pokémon paginados y buscables" incorpora el tope máximo de `size` (100) y la validación explícita de parámetros de paginación inválidos.
- `gym-service`: el requirement "Listar gimnasios con filtrado por ciudad y búsqueda de texto" incorpora el mismo tope máximo de `size` y validación explícita.

## Impact

- **Backend — código**: `GymController` y `PokemonController` (tope + validación de `size`/`page`); `GymService`/`PokemonService` (sin cambios de firma si el clamp vive en el controller); nuevo `com.raids.pkmn.shared` con `GlobalExceptionHandler`, `ErrorResponse` y la constante de tope; nuevas excepciones de dominio en `com.raids.pkmn.raid.exception`; `RaidService` lanza las nuevas excepciones en lugar de `IllegalArgumentException`; se borran los tres handlers actuales.
- **API**: shape de error `{status, message}` sin cambios; tope de `size` documentado en los specs de `pokemon-service` y `gym-service`.
- **Frontend**: sin cambios (lee `error.message`, shape intacto).
- **Tests**: adaptar `PokemonControllerTest`, `RaidControllerTest`, `RaidCreateRequestValidationTest` y los tests de gym que dependan del shape/handlers; añadir tests del tope y del 400 por parámetros inválidos.
