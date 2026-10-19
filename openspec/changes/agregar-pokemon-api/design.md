# Design

## Context
The current backend is a Spring Boot 4 MVC application that serves gym data.  It uses a simple `spring-boot-starter-webmvc` stack and no external authentication.  We need to add a new reactive endpoint, integrate with Keycloak for JWT auth, and cache external API responses in Redis.

## Goals / Non‑Goals
**Goals:**
- Introduce a reactive `/api/v2/pokemon/{name}/sprites` endpoint.
- Cache PokeAPI responses in Redis for 15 minutes.
- Secure all `/api/**` routes with JWT Bearer tokens from Keycloak.
- Generate OpenAPI docs via `springdoc‑openapi‑webflux‑ui`.
- Keep the codebase in Java 21, Spring Boot 4, and Angular 22.

**Non‑Goals:**
- Refactor existing gym endpoints.
- Add any new data persistence beyond Redis caching.
- Introduce a new frontend component (handled separately).

## Decisions
1. **Reactive stack** – Replace `spring-boot-starter-webmvc` with `spring-boot-starter-webflux` and `spring-boot-starter-data-redis-reactive` to support non‑blocking I/O.
2. **HTTP client** – Use `WebClient` (Spring WebFlux) to call the PokeAPI.
3. **Caching** – Use Spring Data Redis Reactive with a `CacheManager` backed by Lettuce.  Cache key is the Pokémon name; TTL 15 minutes.  `@Cacheable("pokemonSprites")` on the service method.
4. **Security** – Add `spring-boot-starter-oauth2-resource-server` and configure `spring.security.oauth2.resourceserver.jwt.issuer-uri` to point to `https://keycloak:8181/realms/pkmn-raids-realm`.  Add a global WebFlux security filter that authorizes `/api/**` with `hasAuthority("ROLE_USER")`.
5. **OpenAPI** – Add `springdoc-openapi-webflux-ui` dependency.  No custom tags; the default `/swagger-ui.html` will expose the new endpoint.
6. **Testing** – Write JUnit 5 unit tests for `PokemonService` using `MockWebServer` to simulate PokeAPI, and integration tests with `WebTestClient` to verify security and caching.
7. **Docker Compose** – Create a `docker-compose.yml` that launches Keycloak, Redis, and the backend image.

## Risks / Trade‑offs
- **Migration risk** – Replacing MVC with WebFlux may affect existing controllers. We keep gym controllers unchanged and only add new reactive endpoints, so risk is limited.
- **Cache consistency** – 15 minute TTL may serve slightly stale data. Acceptable for sprite URLs.
- **External dependency** – The design relies on Keycloak; if Keycloak is down the API will be inaccessible.

## Migration Plan
1. Add new dependencies and configuration.
2. Implement `PokemonService` and `PokemonController`.
3. Configure Redis cache and Keycloak security.
4. Add OpenAPI dependency and verify `/swagger-ui.html`.
5. Add unit and integration tests.
6. Build Docker image and compose file.
7. Deploy to staging and run smoke tests.

## Open Questions
- Do we need to support other sprite types (e.g., `back_default`)?
- Should the service expose a list of all available sprite types or just the two specified? (Currently only `front_default` and `front_shiny`).
- Where should the Keycloak credentials (client secret) be stored? Environment variables or a secret store?
