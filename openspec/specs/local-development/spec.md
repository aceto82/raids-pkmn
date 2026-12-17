## Purpose

Provides a `dev.sh` script at the repository root to run the backend, the frontend, or both in local development. The script is a development tool: it starts the Spring Boot backend and the Angular dev server, and does not build or deploy production artifacts.

## Requirements

### Requirement: dev.sh can run the backend
The system SHALL provide a `dev.sh` script at the repository root that can start the backend independently.

#### Scenario: Run backend only
- **WHEN** a user runs `dev.sh backend`
- **THEN** the script starts the backend and does not start the frontend

### Requirement: dev.sh can run the frontend
The system SHALL provide a `dev.sh` script at the repository root that can start the frontend independently.

#### Scenario: Run frontend only
- **WHEN** a user runs `dev.sh frontend`
- **THEN** the script installs the frontend dependencies and starts the dev server without starting the backend

### Requirement: dev.sh can run both parts at once
The system SHALL provide a way for `dev.sh` to run the backend and the frontend together in a single invocation.

#### Scenario: Run both
- **WHEN** a user runs `dev.sh all`
- **THEN** the script starts the backend in the background (logging to `.dev/backend.log`) and the frontend dev server in the foreground
- **AND** stopping the script (Ctrl+C) also stops the backend

### Requirement: dev.sh documents and validates usage
The system SHALL make `dev.sh` report its expected usage and fail gracefully on invalid or missing arguments.

#### Scenario: Invalid or missing argument
- **WHEN** a user runs `dev.sh` with no arguments or an unsupported target
- **THEN** the script prints its usage and exits with a non-zero exit code