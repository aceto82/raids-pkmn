# Proposal

## Why
The current Raids PKMN application only exposes gym‑related data.  For users to compose raid‑texts that include Pokémon sprite URLs, we need a public API that fetches and caches sprite information from the external PokeAPI.  This will enable the frontend to present sprite previews and allow raid‑text generation to reference sprite URLs without repeated external calls.

## What Changes
* Add a reactive Spring WebFlux controller with `GET /api/v2/pokemon/{name}/sprites` that returns the `front_default` and `front_shiny` URLs.
* Introduce a `PokemonService` that calls the PokeAPI, transforms the response into a DTO, and caches the result in Redis for 15 minutes.
* Migrate the entire backend from Spring MVC to WebFlux, updating dependencies and configuration.
* Integrate JWT Bearer authentication using Keycloak (`pkmn‑raids‑realm`, client `pkmn‑raids‑serv`), protecting all API routes.
* Generate OpenAPI documentation via `springdoc‑openapi‑webflux‑ui` (default `/swagger‑ui.html`).
* Expose actuator endpoints for gyms and Pokémon (`/actuator/health`, etc.) and enable CORS for localhost during development.
* Add a Docker Compose file that launches Keycloak, Redis, and the backend.
* Add unit tests for the new service using JUnit 5.

## Capabilities
### New Capabilities
* **pokemon-sprites** – owns the new API endpoint, caching layer, and documentation.

### Modified Capabilities
* **backend-api** – security configuration changes to use JWT; WebFlux migration.

## Impact
* **Codebase** – new package `com.raids.pkmn.pokemon` with controller, service, DTOs.  Replacement of `spring‑boot‑starter‑webmvc` with `spring‑boot‑starter‑webflux` and adding `spring‑boot‑starter‑data‑redis‑reactive`.
* **Dependencies** – Redis client (Caffeine or Lettuce via Spring Data Redis), Keycloak Spring Security adapter, Springdoc OpenAPI for WebFlux.
* **Infrastructure** – Redis instance (default on port 6379) and Keycloak server (port 8181) to be defined in Docker Compose.
* **Security** – All `/api/**` endpoints become JWT‑protected; Keycloak configuration added to `application.yml`.
* **Documentation** – `/swagger‑ui.html` will expose the new endpoint automatically.
* **Testing** – JUnit 5 tests for `PokemonService` mocking PokeAPI via `MockWebServer`.

---

*Prepared for the Raids PKMN team – 2026‑10‑19.*