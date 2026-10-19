# Tasks

## 1. Setup & Dependencies

- [ ] 1.1 Create package/module structure for the new feature
- [ ] 1.2 Add required Spring Boot starters (`spring-boot-starter-webflux`, `spring-boot-starter-data-redis-reactive`, `spring-boot-starter-oauth2-resource-server`, `springdoc-openapi-webflux-ui`) to `pom.xml`
- [ ] 1.3 Update build profile to use Java 21 and enable reactive support

## 2. Keycloak & Security

- [ ] 2.1 Configure Keycloak realm (`pkmn-raids-realm`) and client (`pkmn-raids-serv`) in `application.yml`
- [ ] 2.2 Set up `spring.security.oauth2.resourceserver.jwt.issuer-uri` and `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` for the realm
- [ ] 2.3 Add global WebFlux security configuration to protect `/api/**` endpoints
- [ ] 2.4 Verify authentication works by calling an existing secured endpoint with a valid JWT

## 3. Redis Caching

- [ ] 3.1 Configure `RedisConnectionFactory` and `CacheManager` with 15‑minute TTL
- [ ] 3.2 Create `PokemonService` with `@Cacheable(value = "pokemonSprites", key = "#name")`
- [ ] 3.3 Test cache hit/miss behavior using unit tests

## 4. PokeAPI Integration

- [ ] 4.1 Implement `PokemonService` using `WebClient` to call `https://pokeapi.co/api/v2/pokemon/{name}`
- [ ] 4.2 Map the PokeAPI response to a DTO containing `front_default` and `front_shiny`
- [ ] 4.3 Handle error cases (404 → `PokemonNotFoundException`, network errors → fallback)

## 5. Controller & API

- [ ] 5.1 Create `PokemonController` with `GET /api/v2/pokemon/{name}/sprites`
- [ ] 5.2 Return a JSON payload with sprite URLs
- [ ] 5.3 Add OpenAPI annotations to expose the endpoint in `/swagger-ui.html`

## 6. Testing

- [ ] 6.1 Write unit tests for `PokemonService` using `MockWebServer` to mock PokeAPI responses
- [ ] 6.2 Write integration tests with `WebTestClient` to verify endpoint, auth, and caching
- [ ] 6.3 Verify actuator `/actuator/health` is available and reports healthy

## 7. Docker Compose

- [ ] 7.1 Add Keycloak service (`quay.io/keycloak/keycloak:26.8.0`) exposing port 8181
- [ ] 7.2 Add Redis service (`redis:alpine`) exposing port 6379
- [ ] 7.3 Add backend service (built from the repo) exposing port 8080
- [ ] 7.4 Verify all services start and communicate correctly

## 8. Documentation & Cleanup

- [ ] 8.1 Update README with new API endpoint and Docker compose usage
- [ ] 8.2 Ensure `application.yml` has sensible defaults and secrets are injected via environment variables
- [ ] 8.3 Remove any temporary debugging code

## 9. Verification & Archive

- [ ] 9.1 Run full test suite and ensure 100% coverage for new code
- [ ] 9.2 Verify that the new endpoint appears in Swagger UI
- [ ] 9.3 Perform a smoke test in a fresh Docker Compose stack
- [ ] 9.4 Archive the change after review