# Proposal

## Why

Los tres listados paginados aceptan `size=0` (`@Min(0)`), lo que produce un contrato inconsistente: en los caminos en memoria (`/api/v1/pokemons` y `/api/v1/raids` con filtro de cercanía) se devuelve HTTP 200 con `content` vacío, `totalElements > 0` y `totalPages = 0`, y en los caminos JPA (`/api/v1/raids` sin filtro y `/api/v1/gyms`) `PageRequest.of(page, 0)` lanza `IllegalArgumentException` que degrada a HTTP 500. Ningún cliente puede navegar una página con `totalPages = 0` y elementos totales positivos, y un error de cliente no debería dar 500.

## What Changes

- **BREAKING** (de facto): `GET /api/v1/raids`, `GET /api/v1/gyms` y `GET /api/v1/pokemons` rechazan `size=0` con HTTP 400 y un mensaje de error descriptivo, igual que ya ocurre con `size` negativo. El frontend nunca envía `size=0` (defaults 8 y 20), así que no se requiere cambio de cliente.
- Se eliminan los guardas `size == 0` que hoy enmascaran el caso en los caminos en memoria, dejando una única regla en el borde web: `size` debe ser al menos 1.
- Se añaden tests de controller que verifican `size=0` → 400 en los tres endpoints.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `raid-service`: el listado de raids activas rechaza `size=0` con HTTP 400 (nuevo requisito; el requisito existente de listado no contemplaba parámetros de paginación inválidos).
- `gym-service`: el requisito de listado de gimnasios amplía "parámetros de paginación inválidos" para incluir `size=0`.
- `pokemon-service`: el requisito de listado de Pokémon amplía "parámetros de paginación inválidos" para incluir `size=0`.

## Impact

- Backend: `RaidController`, `GymController` y `PokemonController` (restricción de `size`); `RaidReadService` y `PokemonCatalogAdapter` (eliminación de guardas `size == 0`); tests de controller de los tres features.
- API: `size=0` pasa de 200 inconsistente / 500 a 400. Sin cambios en defaults (20), tope máximo compartido (100) ni en el resto de parámetros.
- Frontend: ninguno. Sin migraciones de base de datos ni dependencias nuevas.
