# Design: translate-openspec-artifacts-to-spanish

## Context

`openspec/config.yaml` exige que los artefactos de OpenSpec se escriban en español. El repo ya cumple esto en su mayoría (195/222 `.md`), pero 27 artefactos siguen en inglés: 4 specs principales (`backend-api-security`, `project-structure`, `local-development`, `keycloak-docker-compose`) y 23 archivos de changes archivados. Los artefactos recientes (p. ej. el delta de `fix-post-login-redirect`, los specs `frontend` y `raid-service`) ya establecen el modelo a seguir: **prosa y nombres en español, estructura y keywords en inglés**. El CLI (`openspec validate`) parsea encabezados estructurales en inglés (`## Purpose`, `## Requirements`, `### Requirement:`, `#### Scenario:`, delta-headers), por lo que traducirlos rompería la validación.

## Goals / Non-Goals

**Goals:**
- Traducir al español la prosa y los nombres de requisito/escenario de los 27 artefactos en inglés.
- Conservar la semántica intacta (misma intención en cada requisito/escenario).
- Mantener `openspec validate --specs` en 11/11 tras traducir los specs principales.

**Non-Goals:**
- No cambiar comportamiento, contratos ni código de la aplicación.
- No añadir, quitar ni fusionar requisitos (solo se traduce la redacción existente).
- No tocar los 195 artefactos ya en español.
- No regenerar ni reescribir la sustancia de los artefactos; solo se traduce.

## Decisions

### D1 — Reglas de traducción (qué se conserva EN vs. qué se traduce ES)

| Conservar en inglés | Traducir al español |
|---|---|
| Headers estructurales: `# <cap> Specification`, `# Spec Delta`, `## Purpose`, `## Requirements`, `## ADDED/MODIFIED/REMOVED/RENAMED Requirements` | Texto del propósito (`## Purpose`) |
| Prefijos `### Requirement:` y `#### Scenario:` | Nombre tras `### Requirement:` y `#### Scenario:` |
| Headers del template (`# Proposal`, `## Why`, `## What Changes`, `## Capabilities`, `## Impact`, `## Context`, `## Decisions`, …) | Cuerpo de la prosa de requisitos y propósito |
| Marcadores `**WHEN**`, `**THEN**`, `**AND**` | Pasos tras `**WHEN/THEN/AND**` |
| Modal `SHALL` (RFC 2119) | — |
| Identificadores técnicos: clases (`HomeController`, `RequestCache`), endpoints (`/api/v1/...`), claves de config, rutas (`dev.sh`, `.dev/backend.log`), args de comando, herramientas (`Keycloak`, `OAuth 2.0`, `Spring Boot`, `Angular`, `pnpm`) | — |

**Racional:** el CLI parsea los encabezados estructurales y los marcadores; traducirlos rompe `validate`. El modelo reciente ya hace exactamente esto (prosa ES + estructura/keywords EN). **Alternativas descartadas:** traducción total (rompe la validación del CLI); dejar los 27 en inglés (viola `config.yaml` y la convención).

### D2 — `SHALL` y `**WHEN/THEN/AND**` se conservan en inglés

`SHALL` es un modal de ingeniería de requisitos (RFC 2119) y los marcadores `**WHEN/THEN/AND**` estructuran los escenarios. Los artefactos ES recientes los mantienen en inglés ("el sistema SHALL redirigir…", "- **WHEN** la sesión caduca…"). Conservarlos mantiene consistencia y evita ambigüedad semántica.

### D3 — Orden de trabajo: specs principales primero, luego archivados

1. **Specs principales (4)**: se traducen y se verifica `openspec validate --specs` = 11/11 después de este grupo (son las capacidades vivas y las únicas validadas por el CLI).
2. **Archivados (23)**: se traducen con la misma regla; no se re-validan (son snapshots históricos), pero se revisa que la estructura quede intacta.

**Racional:** los specs principales son los de alto valor y los que el CLI valida; validar tras ese grupo acota el radio de cualquier error de estructura. Los archivados se traducen después por consistencia.

### D4 — Traducir también los nombres de requisito/escenario en los specs principales

Los nombres tras `### Requirement:` / `#### Scenario:` se traducen (p. ej. `dev.sh can run the backend` → `dev.sh puede ejecutar el backend`). **Racional:** es lo que hacen los artefactos ES recientes; es seguro porque no hay changes activos y futuros deltas referenciarían los nombres vigentes (en español). **Alternativa descartada:** dejar los nombres en inglés (inconsistente con el resto de specs ES y con `config.yaml`).

### D5 — `skip_specs: true` (traducción docs-only)

La traducción no introduce requisito observable nuevo ni cambia la semántica de los existentes; por tanto no hay delta de specs. Coherente con `decouple-raid-service` y `alias-imports-with-base-paths` (refactors/docs sin cambio de comportamiento).

## Risks / Trade-offs

- **Romper el parseo del CLI** si se traduce un header estructural o un marcador. → *Mitigación:* regla D1 estricta (estructura/marcadores EN) + `openspec validate --specs` = 11/11 tras los specs principales.
- **Matching de futuros deltas** por nombre de requisito. → *Mitigación:* no hay changes activos; los futuros deltas usarán los nombres ES vigentes (D4). Riesgo aceptado y acotado.
- **Reescribir registro histórico** (23 archivados). → *Trade-off:* consistencia lingüística vs. preservar el histórico tal cual se escribió. El usuario eligió alcance completo (27); se acepta reescribir los archivados manteniendo su estructura y sustancia.
- **Calidad de la traducción automática.** → *Mitigación:* traducción revisada manualmente, conservando identificadores técnicos y la semántica de cada requisito; no se regenera contenido.
- **Sin datos sensibles:** ningún artefacto traducido registra credenciales/tokens/secretos (regla de `config.yaml`); la traducción no introduce información sensible.