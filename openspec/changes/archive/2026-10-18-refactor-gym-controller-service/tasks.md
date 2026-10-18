# Tasks

## 1. Service layer

- [x] 1.1 Create `com.raids.pkmn.gym.service.GymService` as a concrete `@Service` class with a single constructor injecting `GymRepository`, exposing `Page<GymInfoRecord> search(String city, Integer level, int page, int size)` that builds `PageRequest.of(page, size)` and dispatches the 4 filter combinations to the repository — verify it compiles with `mvn -q clean compile`
- [x] 1.2 Add `GymInfoRecord getGym(Long id)` to `GymService` returning `repository.findById(id).orElseThrow(() -> new GymNotFoundException(id))` — the service throws the domain exception; HTTP mapping stays in `GymExceptionHandler`

## 2. Controller refactor

- [x] 2.1 Convert `GymController` from record to a `final class` with `private final GymService gymService` and a single Spring-injected constructor, keeping `@RestController`/`@RequestMapping("/api/v1/gyms")` and `DEFAULT_PAGE_SIZE` — verify compilation
- [x] 2.2 Slim the endpoints to delegate: `listGyms` parses params and calls `gymService.search(...)`, then `GymPageResponse.from(...)`; `getGym` calls `gymService.getGym(id)` then `GymResponse.from(...)` — verify no `GymRepository` import remains in the controller (`grep GymRepository backend/src/main/java/com/raids/pkmn/gym/web/GymController.java` finds nothing)

## 3. Tests

- [x] 3.1 Create `GymServiceTest` (unit, Mockito-mocked `GymRepository`) covering: no filters → `findAll`, city only → `findAllByCity`, level only → `findAllByRaidLevel`, both → `findAllByCityAndLevel`, `getGym` found → returns record, `getGym` absent → throws `GymNotFoundException` — verify with `mvn test -Dtest=GymServiceTest`
- [x] 3.2 Run `mvn clean test` — all existing tests (17 + new service tests) must pass with zero failures and zero changes to `GymControllerIntegrationTest`, `GymRepositoryImplTest`, `GymDataLoaderTest`

## 4. Runtime verification

- [x] 4.1 Boot the app and verify byte-identical API behavior: `GET /api/v1/gyms` → 200 with 6 items, `?city=Madrid&level=5` → 1 item, `?city=Tokyo&level=3` → 1 item, `/1` → 200 detail, `/999` → 404 JSON — then stop the app
