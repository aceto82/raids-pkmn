# Design

## Context

El repositorio `aceto82/raids-pkmn` es privado, con 3 workflows de CI
(`backend-ci`, `frontend-ci`, `e2e-ci`) que solo se disparan en
`push`/`pull_request` en `main`. (`docker-build-ci.yml` existía solo en una
rama local nunca fusionada; no forma parte de `main`.) No hay Dependabot, CodeQL ni
dependency-review. `e2e-ci.yml` versiona las credenciales de las identidades
de prueba E2E como literales (excepción documentada). Todo el historial
(458 commits) usa el email personal del autor. El repo ya está verificado
limpio de secretos reales: `.env` nunca fue versionado, el export del realm
no contiene secret y los compose leen todo por variables de entorno.
Ver `proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Cerrar la brecha de credenciales E2E en CI sin romper la suite.
- Añadir la red de seguridad de dependencias y análisis de seguridad que
  pasa a ser gratuita en repos públicos.
- Eliminar el email personal del historial y de la configuración local.
- Dejar el repo publicado y protegido, con LICENSE.

**Non-Goals:**

- Cambios en código de backend o frontend, ni en la API REST.
- Migrar a Renovate ni introducir herramientas de escaneo adicionales
  (SAST/DAST) más allá de CodeQL.
- Reescribir la historia de ningún otro dato (mensajes, fechas, autores).

## Decisions

### Dependabot en lugar de Renovate

Dependabot cubre nativamente los tres ecosistemas del repo (`maven`, `npm`,
`github-actions`) sin runtime ni configuración de bot. Renovate es más
poderoso (reglas de schedule, presets, auto-merge) pero añade una
superficie de configuración que no se justifica para un repo de un
mantenedor. Configuración: actualizaciones semanales, agrupadas por
ecosistema con `update-types: ["minor", "patch"]` y `ignore` de
`version-update:semver-major` para no abrir PRs de major automáticamente.

### CodeQL con autobuild (y sin dependency-review)

Un único workflow de CodeQL con `languages: java, javascript`:
`build-mode: autobuild` para Java (el wrapper Maven construye sin pasos
manuales) y `build-mode: none` para JavaScript/TypeScript (autobuild solo
aplica a lenguajes compilados — error detectado en el primer run y
corregido).

`dependency-review` se implementó y se eliminó como **redundante**: con las
Dependabot alerts activadas, las vulnerabilidades conocidas ya se detectan y
corregen con PRs automáticos de security updates; el valor incremental de
bloquear en el PR frente a detectar tras la fusión no justifica mantener un
workflow adicional (decisión del usuario).

### Credenciales E2E desde GitHub Secrets, con gate para forks

Las seis variables de identidad E2E pasan a `secrets.*` (nombres idénticos a
las variables actuales). El job `e2e` se gatea con
`github.event_name != 'pull_request' || github.event.pull_request.head.repo.full_name == github.repository`:
los PRs desde forks no reciben secrets y fallarían en el provisioning.
Alternativa considerada: mantener los literales por ser desechables —
rechazada porque viola el spec `e2e-testing` y la visibilidad pública hace
la excepción innecesaria.

### Reescritura del historial con git filter-repo

`git filter-repo` (no `filter-branch`, deprecado y lento) reescribe autor y
committer de todos los commits mapeando el email personal al noreply de
GitHub (`8404328+aceto82@users.noreply.github.com`), conservando nombre,
mensajes y fechas. Se hace en un clon de trabajo con respaldo previo,
seguido de `git push --force --all` y `--tags`, y de fijar
`git config user.email` al noreply para commits futuros. Alternativa
descartada: solo corregir commits futuros — el usuario pidió actualizar
también el historial.

### Orden de publicación

Secrets y workflows primero (CI en verde en privado), luego reescritura de
historial, LICENSE y flip de visibilidad. La branch protection se activa
inmediatamente después del flip: en el plan gratuito solo es configurable
en repos públicos, así que la ventana sin protección es de segundos y se
cierra en la misma sesión. Checks obligatorios: los cuatro workflows de CI
más CodeQL.

### LICENSE MIT

MIT: máxima permisividad, sin obligaciones de redistribución. El copyright
queda a nombre de Diego Ortiz con el año actual.

## Risks / Trade-offs

- [La reescritura invalida clones y referencias externas] → Se ejecuta
  antes de publicar (sin forks ni PRs), con clon de respaldo y
  force-push en la misma sesión; los clones previos se descartan.
- [PRs desde forks no reciben secrets y `e2e-ci` falla] → Gate por
  `head.repo.full_name`; el job se salta en forks en lugar de fallar.
- [El schedule corre sobre la rama por defecto y puede fallar por deriva
  de runner] → Es el objetivo: el fallo es visible y accionable, no
  bloquea fusiones.
- [CodeQL `autobuild` puede fallar si el build de Maven cambia] → Si
  ocurre, migrar a `build-mode: manual` con paso de `mvn compile`.
- [Ventana sin branch protection tras el flip] → Flip y protección en la
  misma sesión, protección inmediatamente después.

## Migration Plan

1. Crear los secrets E2E y migrar `e2e-ci.yml`; verificar CI en verde.
2. Añadir `dependabot.yml`, CodeQL y schedules; verificar runs.
3. Reescribir el historial de emails en un clon de trabajo y force-push.
4. Añadir `LICENSE`.
5. `gh repo edit --visibility public --accept-visibility-change-consequences`
   y activar branch protection con checks obligatorios.
6. Verificar: `gh repo view --json visibility`, runs de CI en verde y
   `git log --format='%ae' | sort -u` solo con el noreply.
