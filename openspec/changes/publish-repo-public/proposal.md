# Proposal

## Why

El repositorio es privado y se va a publicar. Hoy no tiene red de seguridad de
dependencias ni escaneo de seguridad automatizado, y el workflow E2E versiona
las credenciales de las identidades de prueba como literales — una excepción
documentada que el spec `e2e-testing` prohíbe. Al pasar a público, CodeQL,
dependency-review y Dependabot dejan de requerir GitHub Advanced Security y los
minutos de Actions son ilimitados, así que conviene cerrar estas brechas antes
de exponer el historial completo (458 commits con email personal).

## What Changes

- Migrar las credenciales de las identidades de prueba E2E de `e2e-ci.yml` a
  GitHub Secrets (`secrets.*`), eliminando los literales del workflow versionado
  y gateando el job para PRs procedentes de forks (que no reciben secrets).
- Añadir Dependabot para los ecosistemas `maven`, `npm` y `github-actions`,
  con PRs semanales agrupados.
- Añadir un workflow de CodeQL (Java y JS/TS) y un workflow de
  `dependency-review` en pull requests.
- Añadir un `schedule` semanal a los workflows de CI para detectar deriva de
  toolchain y de runner entre ejecuciones.
- Reescribir el historial de commits reemplazando el email personal por el
  email noreply de GitHub (`8404328+aceto82@users.noreply.github.com`) y fijar
  ese email en la configuración local de git. **BREAKING** para clones
  existentes: el reescrito exige force-push y los clones previos quedan
  desactualizados.
- Añadir un archivo `LICENSE` (MIT) a la raíz del repositorio.
- Proteger la rama `main` con checks obligatorios de CI (branch protection) y
  cambiar la visibilidad del repositorio a pública mediante `gh repo edit`.

## Capabilities

### New Capabilities

- `ci-security`: escaneo de seguridad y actualización automática de
  dependencias del repositorio — análisis CodeQL, revisión de dependencias en
  PRs, PRs de actualización de Dependabot y ejecuciones programadas de CI para
  detectar deriva.

### Modified Capabilities

- `e2e-testing`: las identidades de prueba también se provisionan en CI desde
  GitHub Secrets; ningún workflow versionado contiene credenciales literales
  de las identidades de prueba.

## Impact

- `.github/workflows/`: `e2e-ci.yml` modificado; nuevos workflows
  (`codeql.yml`, `dependency-review.yml`) y `.github/dependabot.yml`.
- Historial de git: reescritura completa con force-push.
- Configuración del repositorio en GitHub: secrets de E2E, branch protection y
  visibilidad.
- Sin cambios en el código de backend o frontend ni en la API REST.
