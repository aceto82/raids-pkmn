## Why

The repository is a brand-new empty project with no application code or build structure. Before any feature work can begin, the project needs a clear monorepo layout that separates the backend (Java 21 + Spring Boot 4) from the frontend (Angular 22), plus a simple shell script to deploy either part independently or both together.

## What Changes

- Create a monorepo directory structure separating `backend/` (Spring Boot) and `frontend/` (Angular).
- Add minimal scaffolding for each part so they are recognized as independent deployable units.
- Add a `deploy.sh` shell script (at the repo root) that accepts arguments to deploy the backend, the frontend, or both.
- Add the application manifest (`agents.md`) to document the stack for agents.
- **No application feature code**: this change only establishes structure and deployment tooling.

## Capabilities

### New Capabilities
- `project-structure`: Monorepo layout that separates backend and frontend as distinct directories, each with its own build configuration and lifecycle.
- `deployment`: A `deploy.sh` script capable of deploying the backend, the frontend, or both at once through a simple CLI contract.

### Modified Capabilities
<!-- No existing capabilities are being modified; the repo currently has no specs. -->

## Impact

- **Directories**: New `backend/` and `frontend/` directories added at repo root.
- **Tooling**: New `deploy.sh` at repo root.
- **Dependencies**: Introduces Java 21 / Spring Boot 4 toolchain config and Angular 22 config; no shared dependencies yet.
- **Systems**: Local development/deployment workflow.
