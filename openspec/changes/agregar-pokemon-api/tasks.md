# Tasks

## 1. Dependency and configuration
- [ ] 1.1 Add Spring Boot 4 WebFlux, Redis Reactive, and OAuth2 Resource Server starters to `pom.xml`.
- [ ] 1.2 Add `springdoc-openapi-webflux-ui` dependency.
- [ ] 1.3 Update `application.yml` with Keycloak issuer URI and Redis connection.

## 2. Service and controller implementation
- [ ] 2.1 Implement `PokemonService` with a reactive method that uses `WebClient` to call `https://pokeapi.co/api/v2/pokemon/{name}` and maps the response to a DTO.
- [ ] 2.2 Annotate the service method with `@Cacheable("pokemonSprites")` and configure a 15‑minute TTL.
- [ ] 2.3 Create `PokemonController` exposing `GET /api/v2/pokemon/{name}/sprites` and return the DTO.

## 3. Security
- [ ] 3.1 Configure Spring Security for WebFlux to require JWT for `/api/**`.
- [ ] 3.2 Validate Keycloak realm `pkmn‑raids‑realm` and client `pkmn‑raids‑serv`.

## 4. OpenAPI
- [ ] 4.1 Verify that `/swagger‑ui.html` lists the new endpoint.

## 5. Caching
- [ ] 5.1 Configure a Redis `CacheManager` with Lettuce.
- [ ] 5.2 Ensure the TTL is 15 minutes.

## 6. Testing
- [ ] 6.1 Write unit tests for `PokemonService` using `MockWebServer`.
- [ ] 6.2 Write integration tests with `WebTestClient` to verify security, caching, and response structure.

## 7. Docker Compose
- [ ] 7.1 Create `docker-compose.yml` with Keycloak (`quay.io/keycloak/keycloak:26.8.0` port 8181), Redis (`redis:alpine` port 6379), and the backend image.
- [ ] 7.2 Add environment variables for Keycloak client secret and Redis host.

## Workflow follow-up
- [ ] 8.1 Archive the change after review.
- [ ] 8.2 Verify the archived result.
