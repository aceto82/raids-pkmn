# Proposal

## Why
The current Raids PKMN backend does not expose Pokémon sprite data.  The frontend requires sprite URLs to generate raid‑text, but fetching them from the public PokeAPI on each request would exceed the API’s rate limit and add latency.  A dedicated, cached, secure endpoint will allow the UI to request sprite URLs quickly and reliably.

## What Changes
- Add a reactive Spring WebFlux controller exposing `GET /api/v2/pokemon/{name}/sprites`.
- Implement a `PokemonService` that calls the PokeAPI, transforms the response, and caches results in Redis for 15 minutes.
- Migrate the backend to WebFlux (replace `spring-boot-starter-webmvc` with `spring-boot-starter-webflux` and `spring-boot-starter-data-redis-reactive`).
- Secure all `/api/**` routes with JWT Bearer tokens issued by Keycloak (realm `pkmn‑raids‑realm`, client `pkmn‑raids-serv`).
- Generate OpenAPI documentation via `springdoc‑openapi‑webflux‑ui` (default `/swagger‑ui.html`).
- Add unit tests for `PokemonService` using JUnit 5.
- Provide a Docker Compose file with Keycloak, Redis, and the backend.

## Capabilities
### New Capabilities
- **pokemon-api**: Exposes the Pokémon sprite endpoint, caching, and authentication.

### Modified Capabilities
- **backend-api**: Migrates to reactive stack and adds JWT security.

## Impact
- Backend code: new `PokemonService`, controller, security configuration, caching, and dependency updates.
- Frontend: calls to `/api/v2/pokemon/{name}/sprites`.
- Docker: Keycloak and Redis services.
- Tests: new JUnit 5 tests for the service.
