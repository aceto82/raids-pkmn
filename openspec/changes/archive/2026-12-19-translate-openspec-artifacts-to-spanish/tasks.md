# Tasks: translate-openspec-artifacts-to-spanish

Regla de traducción (design D1/D2): conservar en inglés los headers estructurales (`# <cap> Specification`, `# Spec Delta`, `## Purpose`, `## Requirements`, `## ADDED/MODIFIED/REMOVED/RENAMED Requirements`, prefijos `### Requirement:` y `#### Scenario:`, headers del template), los marcadores `**WHEN**`/`**THEN**`/`**AND**`, el modal `SHALL`, y los identificadores técnicos (clases, endpoints, claves de config, rutas, args, herramientas). Traducir al español la prosa del propósito y los nombres/cuerpos de requisitos y escenarios.

## 1. Specs principales (validar tras el grupo)

- [x] 1.1 `openspec/specs/backend-api-security/spec.md`: traducir a ES los requisitos/escenarios/prosa que están en inglés (los ya en español se conservan). Conservar estructura + keywords EN (D1).
- [x] 1.2 `openspec/specs/project-structure/spec.md`: traducir a ES los 4 requisitos EN ("Backend and frontend are separated…", "Backend uses Java 21…", "Frontend uses Angular 22", "Application manifest documents the stack") + propósito. El requisito ya ES ("El backend consolida su configuración…") se conserva.
- [x] 1.3 `openspec/specs/local-development/spec.md`: traducir a ES los 4 requisitos EN ("dev.sh can run the backend/frontend/both…", "dev.sh documents and validates usage") + propósito + escenarios. Conservar `dev.sh`, `.dev/backend.log`, args (`backend`/`frontend`/`all`), `Ctrl+C`.
- [x] 1.4 `openspec/specs/keycloak-docker-compose/spec.md`: traducir a ES el requisito EN ("Keycloak docker-compose provides…") + propósito + escenario. Conservar `Keycloak`, `PostgreSQL`, `docker-compose`, nombres de servicios.
- [x] 1.5 `openspec validate --specs` = **11/11** + revisión de que los headers estructurales (`## Purpose`, `## Requirements`, `### Requirement:`, `#### Scenario:`) y los marcadores `**WHEN/THEN/AND**`/`SHALL` siguen en inglés en los 4 specs.

## 2. Archivados — changes con delta-specs (19 archivos)

- [x] 2.1 `changes/archive/2025-08-31-secure-backend-api/`: traducir `design.md`, `proposal.md`, `tasks.md`, `specs/backend-api-security/spec.md`, `specs/gym-service/spec.md` (5 archivos).
- [x] 2.2 `changes/archive/2026-08-31-setup-project-structure/`: traducir `design.md`, `proposal.md`, `tasks.md`, `specs/deployment/spec.md`, `specs/project-structure/spec.md` (5 archivos).
- [x] 2.3 `changes/archive/2026-10-19-create-keycloak-docker-compose-with-postgres/`: traducir `design.md`, `proposal.md`, `tasks.md`, `specs/deployment/keycloak-docker-compose/spec.md` (4 archivos).
- [x] 2.4 `changes/archive/2026-10-28-backend-spring-security-keycloak/`: traducir `design.md`, `proposal.md`, `tasks.md`, `specs/backend-api-security/spec.md` (4 archivos).
- [x] 2.5 `changes/archive/2026-12-18-higiene-menores-backend/specs/backend-api-security/spec.md`: traducir el delta-spec EN (1 archivo; el proposal/design/tasks de ese change ya están en ES).

## 3. Archivados — tasks.md sueltos (4 archivos)

- [x] 3.1 `changes/archive/2026-10-18-create-gym-microservice/tasks.md`: traducir la lista de tareas EN.
- [x] 3.2 `changes/archive/2026-10-18-refactor-gym-controller-service/tasks.md`: traducir la lista de tareas EN.
- [x] 3.3 `changes/archive/2026-10-18-upgrade-spring-boot-4-1-1/tasks.md`: traducir la lista de tareas EN.
- [x] 3.4 `changes/archive/2026-12-15-frontend-raid-generator/tasks.md`: traducir la lista de tareas EN.

## 4. Verificación final

- [x] 4.1 `openspec validate --specs` = **11/11** (re-confirmar tras todos los grupos).
- [x] 4.2 Revisión de integridad estructural: ningún header estructural, marcador `**WHEN/THEN/AND**`, `SHALL` ni identificador técnico se tradujo en los 27 archivos (grep de estructura EN intacta + revisión de muestra).
- [x] 4.3 Re-escaneo de idioma (heurística ES/EN): los 27 archivos pasan a clasificarse como ES (0 EN restantes bajo `openspec/`).