# Tasks

## 1. Create Docker Compose File

- [x] 1.1 Create `docker-compose.yml` with Keycloak and PostgreSQL services as defined in the spec. Verify that the file includes ...
- [x] 1.2 Ensure the file is located in the project root so it can be used by CI and local developers.

## 2. Validate Deployment

- [x] 2.1 Run `docker compose up -d` in the directory containing the compose file. Verify that both services start and are healthy.
- [x] 2.2 Verify that Keycloak is reachable on port 8181 and that the PostgreSQL database is accessible by Keycloak.
- [x] 2.3 Run `docker compose down` to stop services and remove containers, ensuring the named volume persists for Postgres data.
