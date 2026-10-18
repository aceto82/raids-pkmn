# Tasks

## 1. Version bump

- [x] 1.1 Update `backend/pom.xml`: change `spring-boot-starter-parent` version from `4.0.0` to `4.1.1` — verify with `mvn help:evaluate -Dexpression=project.parent.version -q -DforceStdout` outputs `4.1.1`
- [x] 1.2 Verify the BOM resolves all declared dependencies (webmvc, spring-data-commons, test starters) without version conflicts — run `mvn -q dependency:resolve` and confirm zero errors

## 2. Compile & migrate by findings

- [x] 2.1 Run `mvn clean compile` on 4.1.1 — if compilation fails due to APIs deprecated in 4.0 and removed in 4.1, apply the minimal rename/fix in `backend/src/main/java` and re-compile; if it compiles clean, no code changes are needed
- [x] 2.2 Run `mvn clean test` — all 17 existing tests must pass with zero failures; if a test fails due to a 4.1 behavioral or API change (e.g. Jackson config, MockMvc), apply the minimal fix in test or main code and re-run

## 3. Runtime verification

- [x] 3.1 Boot the app (`mvn spring-boot:run`) and verify the Gym API behaves identically: `GET /api/v1/gyms` → 200 with 6 items + pagination metadata, `GET /api/v1/gyms?city=Madrid&level=5` → filtered, `GET /api/v1/gyms/1` → 200 detail, `GET /api/v1/gyms/999` → 404 JSON — then stop the app

## 4. Documentation check

- [x] 4.1 Grep project docs (`README.md`, `backend/src/main/java/com/raids/pkmn/gym/README.md`, `AGENTS.md`) for a hardcoded Spring Boot version — update only if one is mentioned; otherwise no change
