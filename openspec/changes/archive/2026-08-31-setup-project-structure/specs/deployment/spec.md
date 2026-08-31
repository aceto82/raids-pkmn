## Purpose

Provides a `deploy.sh` script at the repository root to deploy the backend, the frontend, or both at once through a simple CLI contract.

## ADDED Requirements

### Requirement: deploy.sh can deploy the backend
The system SHALL provide a `deploy.sh` script at the repository root that can deploy the backend independently.

#### Scenario: Deploy backend only
- **WHEN** a user runs `deploy.sh backend`
- **THEN** the script deploys the backend and does not deploy the frontend

### Requirement: deploy.sh can deploy the frontend
The system SHALL provide a `deploy.sh` script at the repository root that can deploy the frontend independently.

#### Scenario: Deploy frontend only
- **WHEN** a user runs `deploy.sh frontend`
- **THEN** the script deploys the frontend and does not deploy the backend

### Requirement: deploy.sh can deploy both parts at once
The system SHALL provide a way for `deploy.sh` to deploy the backend and the frontend together in a single invocation.

#### Scenario: Deploy both
- **WHEN** a user runs `deploy.sh all` (or an equivalent combined flag)
- **THEN** the script deploys both the backend and the frontend

### Requirement: deploy.sh documents and validates usage
The system SHALL make `deploy.sh` report its expected usage and fail gracefully on invalid or missing arguments.

#### Scenario: Invalid or missing argument
- **WHEN** a user runs `deploy.sh` with no arguments or an unsupported target
- **THEN** the script prints its usage and exits with a non-zero exit code
