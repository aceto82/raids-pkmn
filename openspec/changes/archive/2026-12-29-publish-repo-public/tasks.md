# Tasks

## 1. Credenciales E2E desde GitHub Secrets

- [x] 1.1 Crear los seis secrets de GitHub para las identidades de prueba E2E (usuario y contraseña de las tres identidades: principal, secundaria y administrador), con los mismos valores que hoy usa el workflow, y verificar que `gh secret list` los muestra
- [x] 1.2 Migrar el bloque `env` de `.github/workflows/e2e-ci.yml` para leer las credenciales desde `secrets.*`, actualizar el comentario y verificar que `grep -nE 'E2E_(PRIMARY|SECONDARY|ADMIN)_(USERNAME|PASSWORD): [^$]' .github/workflows/e2e-ci.yml` no devuelve literales
- [x] 1.3 Gatear el job `e2e` para que no se ejecute en PRs desde forks (`head.repo.full_name` distinto del repositorio) y verificar que el workflow sigue válido con `gh workflow view e2e-ci.yml`
- [x] 1.4 Hacer push y verificar que el run de `e2e-ci` en `main` termina en verde con las credenciales desde secrets

## 2. Dependabot

- [x] 2.1 Crear `.github/dependabot.yml` con ecosistemas `maven`, `npm` y `github-actions`, actualizaciones semanales agrupadas por ecosistema con `update-types: ["minor", "patch"]` e `ignore` de actualizaciones `version-update:semver-major`, y verificar que el YAML parsea (`python3 -c "import yaml,sys; yaml.safe_load(open('.github/dependabot.yml'))"`)

## 3. Escaneo de seguridad

- [x] 3.1 Crear `.github/workflows/codeql.yml` con `github/codeql-action`, lenguajes `java` y `javascript`, `build-mode: autobuild` para Java y `none` para JavaScript (autobuild no aplica a lenguajes interpretados), disparado en push a `main`, `pull_request` y `schedule` semanal, y verificar que el workflow aparece en `gh workflow list`
- [x] 3.2 Eliminar `.github/workflows/dependency-review.yml` como redundante con las Dependabot alerts activadas (decisión del usuario), y verificar que el repo ya no lo contiene (`git grep -rn dependency-review -- .github/` sin resultados)
- [x] 3.3 Verificar en un PR de prueba que CodeQL reporta resultados (PR #12: `Analyze (java)` y `Analyze (javascript)` en pass); dependency-review eliminado (3.2)

## 4. Schedule semanal de CI

- [x] 4.1 Añadir `schedule` semanal (cron, p. ej. lunes 06:00 UTC) a `backend-ci.yml`, `frontend-ci.yml` y `e2e-ci.yml` (los tres workflows de CI de `main`; `docker-build-ci.yml` no existe en `main` — fue creado en una rama nunca fusionada), y verificar que cada workflow declara el trigger con `grep -A2 'schedule:' .github/workflows/*.yml`

## 5. Reescritura de emails del historial

- [x] 5.1 Crear un clon de respaldo del repositorio fuera del árbol de trabajo y verificar que `git -C <respaldo> log --oneline | wc -l` coincide con el número de commits
- [x] 5.2 En un clon de trabajo, ejecutar `git filter-repo` mapeando el email personal a `8404328+aceto82@users.noreply.github.com` en autor y committer, y verificar que `git log --format='%ae|%ce' | sort -u` solo muestra el noreply
- [x] 5.3 Reañadir el remote `origin`, hacer `git push --force --all` y `git push --force --tags`, y verificar con `git ls-remote --heads origin` que las ramas remotas coinciden con el historial reescrito
- [x] 5.4 Fijar `git config user.email` al noreply en el repo local y verificar con `git config user.email`

## 6. LICENSE

- [x] 6.1 Crear `LICENSE` en la raíz con el texto MIT a nombre de Diego Ortiz y el año actual, y verificar que `head -3 LICENSE` muestra la licencia MIT

## 7. Publicación y protección

- [x] 7.1 Cambiar la visibilidad con `gh repo edit --visibility public --accept-visibility-change-consequences` y verificar que `gh repo view --json visibility` devuelve `PUBLIC`
- [x] 7.2 Activar branch protection en `main` exigiendo los checks de `backend-ci`, `frontend-ci`, `e2e-ci` y CodeQL, y verificar con `gh api repos/aceto82/raids-pkmn/branches/main/protection` que los checks obligatorios están configurados

## 8. Verificación final

- [x] 8.1 Verificar que todos los workflows de CI están en verde en `main` (`gh run list --branch main --limit 10`) y que la pestaña de seguridad muestra el análisis CodeQL y la configuración de Dependabot
- [x] 8.2 Verificar que ningún archivo versionado contiene credenciales literales de las identidades de prueba (`git grep -nE 'E2E_(PRIMARY|SECONDARY|ADMIN)_PASSWORD' -- ':!*.md'` solo debe coincidir en `.github/workflows/e2e-ci.yml` como referencia a `secrets.*`)

## Workflow follow-up

- Archivar el change tras completar la implementación y la verificación.
- Confirmar que el spec `ci-security` y el delta de `e2e-testing` se fusionaron en `openspec/specs/`.
