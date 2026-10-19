# Design

## Context
The current backend uses Spring Boot 4 with MVC (`spring‑boot‑starter‑webmvc`) and a relational persistence layer.  The new feature requires a fully reactive stack, JWT authentication via Keycloak, Redis caching, and OpenAPI documentation.  All existing gym‑related endpoints remain unchanged, but the new controller will be added to the API namespace `/api/v2/pokemon`.

## Goals / Non‑Goals
**Goals:**
- Expose a `GET /api/v2/pokemon/{name}/sprites` endpoint that returns the `front_default` and `front_shiny` URLs from the PokeAPI.
- Use Spring WebFlux and `WebClient` for reactive, non‑blocking calls.
- Cache responses in Redis for 15 minutes using Spring Data Redis Reactive.
- Protect all `/api/**` routes with JWT Bearer tokens issued by Keycloak.
- Generate OpenAPI docs with `springdoc‑openapi‑webflux‑ui` at the default `/swagger‑ui.html`.

**Non‑Goals:**
- No changes to gym data or frontend UI.
- No introduction of additional external services beyond Keycloak, Redis, and PokeAPI.
- No modifications to the existing Spring Boot MVC controllers.

## Decisions
- **Reactive stack**: Replace `spring‑boot‑starter‑webmvc` with `spring‑boot‑starter‑webflux` and `spring‑boot‑starter‑data‑redis‑reactive`.
- **HTTP client**: Use `WebClient` (Spring WebFlux) for calls to `https://pokeapi.co/api/v2/pokemon/{name}`.
- **Caching**: Configure a `CacheManager` backed by Redis (Lettuce).  Use `@Cacheable(value = "pokemonSprites", key = "#name")` with `CacheConfigurationCustomizer` to set a 15‑minute TTL.
- **Auth**: Add `spring‑boot‑starter‑oauth2‑resource‑server` and Keycloak adapter.  Configure `spring.security.oauth2.resourceserver.jwt.issuer-uri` to point to the Keycloak realm.  All `/api/**` routes are secured with `@PreAuthorize("isAuthenticated()")` or via `HttpSecurity#authorizeExchange` in a WebFlux security config.
- **OpenAPI**: Add `springdoc-openapi-webflux-ui`.  No custom tags needed; the default `/swagger‑ui.html` will expose the new endpoint.
- **Docker Compose**: Use `keycloak` image `quay.io/keycloak/keycloak:26.8.0` (port 8181), `redis:alpine` (port 6379), and the built backend image.

## Risks / Trade‑offs
- **Migration complexity**: Switching from MVC to WebFlux requires changing all controller annotations, request/response handling, and potentially the build profile.  Careful integration testing is needed.
- **Redis latency**: If Redis is unavailable, the endpoint will fail.  We will add a fallback that returns an empty sprite list if cache miss and network error.
- **Keycloak setup**: Requires provisioning realm, client, and client secret.  The Docker compose file will include environment variables for the Keycloak container.
- **Testability**: Reactive code can be harder to test; we’ll use `MockWebServer` and `WebTestClient` for integration tests.

---

*Prepared for the Raids PKMN team – 2026‑10‑19.*