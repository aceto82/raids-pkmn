## Context

The repository is empty apart from OpenSpec/OpenCode tooling. See proposal.md - Why. This change establishes a monorepo layout and deployment tooling; no feature code exists yet, so the design focuses on directory structure and a deploy script contract. The intended application: users generate a formatted text about a Pokémon GO raid, copy it to the clipboard, and share it to convoke other players. Backend = Java 21 + Spring Boot 4; frontend = Angular 22.

## Goals / Non-Goals

**Goals:**
- Clear separation of backend and frontend as independent deployable units at the repo root.
- Minimal build scaffolding so each part is recognizable and buildable on its own.
- A single `deploy.sh` at the repo root that can deploy backend, frontend, or both.

**Non-Goals:**
- Any feature functionality (raid generation, clipboard, chat sharing).
- Wiring backend↔frontend communication or CI/CD.
- Containerization or production hosting configuration.

## Decisions

- **Monorepo layout** (`backend/` + `frontend/` at root) over separate repos or a single-module layout.
  - *Rationale*: Part of a single product; shared context and tooling; matches the request to "differenciar backend del frontend".
  - *Alternatives considered*: separate repos (more overhead, worse discoverability); single app mixing both (defeats the goal).
- **deploy.sh at repo root** with a positional target argument.
  - Contract: `deploy.sh backend`, `deploy.sh frontend`, `deploy.sh all` (or an equivalent combined flag); no/unknown argument prints usage and exits non-zero.
  - *Rationale*: Simple, discoverable CLI; matches the request to deploy "una de la otra o ambas a la vez".
  - *Alternatives considered*: separate scripts per part (more files, no combined deploy); Makefile (extra tooling, non-obvious).
- **Minimal scaffolding**: `backend` gets a Spring Boot project skeleton (e.g. `pom.xml` targeting Java 21 / Spring Boot 4); `frontend` gets an Angular project skeleton (e.g. `angular.json` / `package.json` targeting Angular 22).
  - *Rationale*: establishes buildability without prematurely specifying feature-heavy dependencies.
  - *Note*: actual scaffold method (Spring Initializr vs manual) is an implementation detail for apply.

## Risks / Trade-offs

- [Exact scaffold commands may not be available on the machine] → Mitigation: apply verifies tool availability (mvn/java, node/npm/npx) and falls back to minimal manual config files.
- [`all` target semantics may be ambiguous] → Mitigation: treat `all` as invoking backend then frontend sequentially; keep ordering consistent and documented in usage text.
- [Minimal scaffolding may later need restructuring] → Mitigation: keep directories independent so restructuring is localized per part.
