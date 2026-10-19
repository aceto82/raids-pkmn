# Spec Delta

## Purpose
Exposes a REST endpoint that returns Pokémon sprite URLs. The endpoint is secured, reactive, and caches responses in Redis for 15 minutes.

## ADDED Requirements

### Requirement: Provide sprite URLs
The system SHALL expose a `GET /api/v2/pokemon/{name}/sprites` endpoint that returns a JSON payload containing the `front_default` and `front_shiny` URLs from the PokeAPI.

#### Scenario: Successful sprite retrieval
- **WHEN** a valid Pokémon name is supplied and the PokeAPI returns data
- **THEN** the service returns HTTP 200 with a JSON body:
  ```json
  {
    "name": "pikachu",
    "sprites": [
      {"type": "front_default", "url": "<url>"},
      {"type": "front_shiny", "url": "<url>"}
    ]
  }
  ```

### Requirement: Secure endpoint
The system SHALL require a valid JWT Bearer token issued by the Keycloak realm `pkmn‑raids‑realm` to access the endpoint.

#### Scenario: Unauthorized access
- **WHEN** a request is made without a JWT or with an invalid token
- **THEN** the service returns HTTP 401.

### Requirement: Cache responses
The system SHALL cache the PokeAPI response for a given Pokémon name in Redis for 15 minutes, and serve subsequent requests from the cache.

#### Scenario: Cached response
- **WHEN** a cached response exists for the Pokémon name
- **THEN** the service returns the cached JSON payload without calling PokeAPI.

### Requirement: Handle missing Pokémon
The system SHALL return HTTP 404 with a JSON error message if the PokeAPI returns a 404.

#### Scenario: Non‑existent Pokémon
- **WHEN** a non‑existent Pokémon name is supplied
- **THEN** the service returns HTTP 404 with body `{"error": "Pokemon not found"}`.

---

**Note:** These requirements are written as new capability `pokemon-api`. No delta of an existing capability is required.
