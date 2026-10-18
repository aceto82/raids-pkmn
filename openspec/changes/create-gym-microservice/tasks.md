# Tasks

## 1. Model DTOs

- [x] 1.1 Create `Record GpsCoordinates(double latitude, double longitude)` in `com.raids.pkmn.gym.model` and verify it compiles — validates the nested record structure
- [x] 1.2 Create `record GymInfoRecord(Long id, String name, String address, String city, Integer raidLevel, GpsCoordinates coordinates)` and verify compilation — validates the main domain model

## 2. Gym Data Loader (JSON)

- [x] 2.1 Create `src/main/resources/gyms.json` with at least 3 realistic gym entries (name, address, city, raidLevel, coordinates) and verify it is valid JSON — parses with `jq . gyms.json`
- [x] 2.2 Create `GymDataLoader` class that reads `gyms.json` from classpath using `Resources/ResourceLoader` at startup, deserializes it into `List<GymInfoRecord>`, and returns the list — verify unit test with a mock resource returns exactly 3 items
- [x] 2.3 Register `GymDataLoader` as a Spring `@Component` or `@Bean` so it loads automatically on boot — verify `ApplicationReadyEvent` fires without errors

## 3. Gym Repository (In-memory)

- [x] 3.1 Create `GymRepository` interface with methods: `findAll(Pageable pageable)`, `findAllByCity(String city, Pageable pageable)`, `findAllByRaidLevel(Integer level, Pageable pageable)`, `findAllByCityAndLevel(String city, Integer level, Pageable pageable)`, `findById(Long id)` — verify it compiles against Spring Data `Page<T>` return types
- [x] 3.2 Implement `GymRepositoryImpl` backed by an in-memory `List<GymInfoRecord>` populated by `GymDataLoader`, implementing all repository methods with Java Streams and filtering — verify unit tests cover: all items, city filter, level filter, combined filters, not-found by ID

## 4. Gym Controller (REST)

- [x] 4.1 Create `GymController` with `@RequestMapping("/api/v1/gyms")` and implement GET `/` (list with pagination + optional city/level params) and GET `/{id}` detail endpoints — verify with Spring MVC ` MockMvc` or `@SpringBootTest`
- [x] 4.2 Create `GymController` error handling: `@ExceptionHandler` or `@RestControllerAdvice` to return HTTP 404 JSON for not-found gym, and 400 for invalid pagination params — verify 404 scenario with `MockMvc`

## 5. Response DTOs

- [x] 5.1 Create `response GymResponse(GymInfoRecord)` mapping record → JSON (all fields, no nested GymInfoRecord wrapper) — verify JSON serialization output matches spec
- [x] 5.2 Create `response GymPageResponse(Page<GymResponse>)` with paginated structure: content array, totalPages, totalElements, pageNumber, pageSize — verify JSON shape matches the spec's pagination metadata requirement

## 6. Integration Tests

- [x] 6.1 Write `@DataJpaTest`‑style `@SpringBootTest` for `GET /api/v1/gyms` without filters → verify HTTP 200 with all items
- [x] 6.2 Write `@SpringBootTest` for `GET /api/v1/gyms?city=Madrid` → verify only matching city items returned
- [x] 6.3 Write `@SpringBootTest` for `GET /api/v1/gyms?level=5` → verify only level 5 items returned
- [x] 6.4 Write `@SpringBootTest` for `GET /api/v1/gyms?city=Tokyo&level=3` → verify both filters applied
- [x] 6.5 Write `@SpringBootTest` for `GET /api/v1/gyms/999` → verify HTTP 404
- [x] 6.6 Write `@SpringBootTest` for `GET /api/v1/gyms?page=1&size=10` → verify pagination metadata is correct

## 7. Validation & Documentation

- [x] 7.1 Run `mvn clean test` and verify all tests pass — check test output for zero failures
- [x] 7.2 Verify `GET /api/v1/gyms` responds with `200 OK` using `curl localhost:8080/api/v1/gyms` — verify curl output is valid JSON with expected fields
- [x] 7.3 Add a brief README snippet in `backend/src/main/java/com/raids/pkmn/gym/README.md` documenting the Gym API endpoints and expected request/response shapes — verify the document is self-contained

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result in the main spec.
