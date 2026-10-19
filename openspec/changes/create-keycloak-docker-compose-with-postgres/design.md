# Design

## Context

The project currently lacks a standardized, automated deployment mechanism for Keycloak. Existing infrastructure relies on manual Docker run commands or separate scripts, making local development and CI setups cumbersome.

## Goals / Non-Goals

**Goals:**

- Provide a single docker-compose.yml that defines Keycloak and PostgreSQL services with appropriate configuration.
- Ensure services are properly networked and persistent volumes are used for Postgres data.
- Keep configuration minimal but sufficient for local development and CI use.

**Non-Goals:**

- Full Keycloak configuration beyond the Docker Compose file (e.g., realm imports, users, client configs).
- Advanced deployment features such as scaling, clustering, or HA setups.
- Integration with existing CI/CD pipelines beyond the `docker compose up` command.

## Decisions

- **Images:** Use `quay.io/keycloak/keycloak:latest` for Keycloak and `postgres:15` for PostgreSQL.
- **Environment variables:** Provide KEYCLOAK_ADMIN and KEYCLOAK_ADMIN_PASSWORD for admin access; expose Postgres credentials via POSTGRES_USER and POSTGRES_PASSWORD. Keycloak will consume these through its environment variables (`KEYCLOAK_DB_VENDOR`, `KEYCLOAK_DB_USER`, etc.).
- **Volumes:** Create a named volume `keycloak-data` for PostgreSQL data persistence. No volume needed for Keycloak unless custom configuration is required.
- **Network:** Create a dedicated network `keycloak_net` to isolate services.
- **Ports:** Expose Keycloak on host port 8181 and db port 5433.

## Risks / Trade-offs

- **Data loss risk:** If the `keycloak-data` volume is removed, Postgres data will be lost. Mitigation: document volume usage and backup procedures.
- **Credential exposure:** Environment variables are exposed in the compose file. Mitigation: advise using `.env` files or Docker secrets in production.
- **Version compatibility:** The chosen images may change behavior. Mitigation: pin image tags or regularly update and test.