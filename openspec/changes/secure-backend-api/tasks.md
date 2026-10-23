# Tasks

## 1. Setup and Configuration

- [x] 1.1 Add Keycloak Spring Security dependency to `backend/pom.xml` and verify Maven resolves.
- [x] 1.2 Add Keycloak configuration properties to `backend/src/main/resources/application.yml` (realm, client-id, client-secret, auth-server-url) sourced from environment variables.
- [x] 1.3 Create `KeycloakSecurityConfig` class extending `KeycloakWebSecurityConfigurerAdapter` and enable global method security.
- [x] 1.4 Update `docker-compose.yml` to include Keycloak service (using official image) and set environment variables for realm and client.

## 2. Secure Endpoints

- [x] 2.1 Annotate `GymController` endpoints with `@PreAuthorize("isAuthenticated()")` to enforce authentication.
- [x] 2.2 Add unit tests in `backend/src/test/java/.../GymControllerTest.java` to verify 401 for unauthenticated requests.
- [x] 2.3 Add integration tests with a mocked Keycloak token to verify 200 for authenticated requests.

## 3. Documentation

- [x] 3.1 Update README or internal docs to explain how to run the backend with Keycloak.
- [x] 3.2 Add Docker instructions for setting up Keycloak in the dev environment.

## 4. Verification

- [x] 4.1 Run `mvn test` to ensure all tests pass.
- [x] 4.2 Deploy the application locally with `docker-compose up` and confirm that hitting `/api/v1/gyms` without a token returns 401.
- [x] 4.3 Confirm that providing a valid Keycloak token returns the expected data.
