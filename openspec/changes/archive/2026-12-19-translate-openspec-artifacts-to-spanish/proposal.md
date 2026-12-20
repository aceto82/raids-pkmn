# Proposal: translate-openspec-artifacts-to-spanish

## Why

`openspec/config.yaml` establece que los artefactos de OpenSpec (proposal, specs, design, tasks) se escriben en español, y la mayoría del repo ya lo cumple (195 de 222 archivos `.md`). Sin embargo, **27 artefactos siguen en inglés**: los 4 specs principales `backend-api-security`, `project-structure`, `local-development` y `keycloak-docker-compose`, más 23 archivos de changes archivados (proposal/design/tasks/delta-specs de los changes `secure-backend-api`, `setup-project-structure`, `create-keycloak-docker-compose-with-postgres`, `backend-spring-security-keycloak` y algunos `tasks.md` sueltos). Traducirlos alinea la documentación con la convención del proyecto y mejora la legibilidad para el equipo hispanohablante, sin tocar comportamiento alguno.

## What Changes

- **Traducción al español** de la prosa y los nombres de requisito/escenario de los **27 artefactos en inglés**, siguiendo el modelo ya establecido en los artefactos recientes (p. ej. el delta de `fix-post-login-redirect`):
  - **Se conservan en inglés** (estructural / palabras clave que parsea o espera el CLI y la convención del repo):
    - Headers estructurales: `# <cap> Specification`, `# Spec Delta`, `## Purpose`, `## Requirements`, `## ADDED/MODIFIED/REMOVED/RENAMED Requirements`, los prefijos `### Requirement:` y `#### Scenario:`, y los headers del template (`# Proposal`, `## Why`, `## What Changes`, `## Capabilities`, `## Impact`, etc.).
    - Marcadores de escenario: `**WHEN**`, `**THEN**`, `**AND**`.
    - Modal derequirements engineering: `SHALL` (RFC 2119).
    - Identificadores técnicos: nombres de clase/método (`HomeController`, `RequestCache`), endpoints (`/api/v1/...`), claves de configuración, rutas de archivo (`dev.sh`, `.dev/backend.log`), argumentos de comando, nombres de herramientas (`Keycloak`, `OAuth 2.0`, `Spring Boot`, `Angular`, `pnpm`).
  - **Se traducen al español**: el texto del propósito, los nombres tras `### Requirement:` y `#### Scenario:`, y el cuerpo de la prosa (incluidos los pasos tras los marcadores `**WHEN/THEN/AND**`).
- **Sin BREAKING**: es una traducción docs-only; no cambia comportamiento, contratos, ni la semántica de ningún requisito. Los requisitos conservan su significado; solo cambia el idioma de su redacción.
- **`skip_specs: true`**: al ser traducción de artefactos sin cambio de comportamiento observable, no genera delta de specs (coherente con `decouple-raid-service` y `alias-imports-with-base-paths`).

## Capabilities

Este change es una **traducción de documentación sin cambio de comportamiento**. Los specs principales traducidos (`backend-api-security`, `project-structure`, `local-development`, `keycloak-docker-compose`) conservan exactamente los mismos requisitos y escenarios; solo se traducen sus nombres y prosa al español. Por tanto **no lleva delta de spec** (`skip_specs: true`).

### Modified Capabilities

(ninguna — `skip_specs: true`)

### New Capabilities

(ninguna)

### Removed Capabilities

(ninguna)

## Impact

- **Archivos afectados**: 27 `.md` bajo `openspec/`:
  - 4 specs principales: `specs/backend-api-security/spec.md`, `specs/project-structure/spec.md`, `specs/local-development/spec.md`, `specs/keycloak-docker-compose/spec.md`.
  - 23 archivos archivados bajo `changes/archive/` (proposal/design/tasks/delta-specs de 9 changes históricos).
- **Validación**: `openspec validate --specs` debe seguir en **11/11** tras traducir los specs principales (los headers estructurales en inglés garantizan que el CLI siga parseando). Los changes archivados no se re-validan, pero se traducen con la misma regla.
- **Nombres de requisito/escenario**: traducirlos en los specs principales es seguro — no hay changes activos, y futuros deltas referenciarían los nombres vigentes (en español, como manda la convención).
- **Riesgo bajo**: la traducción preserva la estructura; el riesgo principal (romper el parseo del CLI) se evita dejando en inglés los headers estructurales, los marcadores `**WHEN/THEN/AND**`, `SHALL` y los identificadores técnicos, y se verifica con `openspec validate --specs`.
- **Sin credenciales**: ningún artefacto registra credenciales, contraseñas, tokens ni secretos (regla de los artefactos de `config.yaml`); la traducción no introduce datos sensibles.