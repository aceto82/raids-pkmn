# Design

## Context

Verificado en la exploración (2026-12-19):

- El frontend tiene los cuatro quality gates como scripts pnpm
  (`lint`, `format:check`, `test`, `build`), todos en verde localmente:
  229 tests en Chrome 159 headless, lint y format sin hallazgos.
- El builder de test es `@angular/build:karma` en `angular.json`, **sin
  `karma.conf` propio**: su config integrada usa `browsers: ['Chrome']`
  (*headed*, exige servidor X — verificado en el fuente del builder
  `karma-config.js` y en los dos primeros runs de CI) y provee además el
  custom launcher `ChromeHeadlessNoSandbox`
  (`--no-sandbox --headless --disable-gpu --disable-dev-shm-usage`). El
  browser se resuelve vía `CHROME_BIN` (verificado: ejecución local con
  `CHROME_BIN=/usr/bin/chromium` pasa la suite completa).
- `frontend/package.json` declara `packageManager: pnpm@11.24.0`; el Node local
  es v24.22.1.
- `browser-actions/setup-chrome@v2` descarga Chrome for Testing y expone su
  ruta en el output `chrome-path`; según su README **no** setea `CHROME_BIN`
  automáticamente (hay que cablearlo explícitamente en el paso que lo consuma).
  Su input `chrome-version` por defecto es `latest`.
- Los runners `ubuntu-latest` de GitHub ya incluyen Chrome preinstalado; la
  descarga explícita no es estrictamente necesaria, pero hace determinista el
  aprovisionamiento sin depender de la versión que traiga la imagen.
- `backend-ci.yml` es el patrón a seguir: disparadores `push` a `main` +
  `pull_request`, `concurrency` con `cancel-in-progress`, acciones pineadas a
  mayor (`checkout@v6`, `setup-java@v5`, `cache@v6`), comentarios en español.
- Repo privado: free tier de 2.000 min/mes; un run de backend estimado ~4–7
  min, el de frontend ~3–5 min con caché de pnpm.

Restricción del usuario: **no modificar archivos del proyecto** (ni `karma.conf`,
ni `angular.json`, ni `package.json`); todo debe caber en el workflow.

Ver proposal.md para la motivación completa.

## Goals / Non-Goals

**Goals:**

- Que los cuatro gates del frontend corran en cada push a `main` y en cada PR.
- Aprovisionamiento del browser 100% dentro del workflow (descarga + `CHROME_BIN`).
- Toolchain determinista: pnpm desde `packageManager`, Node pineado 24,
  dependencias exactas del lockfile.
- Runs dentro de la cuota gratuita con mitigaciones (caché, cancelación).

**Non-Goals:**

- Filtro por rutas (`paths:`), status checks requeridos, jobs de despliegue.
- Cambios en la configuración de Karma, el builder de test, los scripts de
  `package.json` o `tsconfig.json`.
- Cobertura de código, tests E2E (Playwright) o regresión visual.
- Pinear la versión de Chrome (se usa `latest`; pineable después sin tocar
  specs ni tasks).

## Decisions

1. **Workflow aparte `.github/workflows/frontend-ci.yml`, espejo de
   `backend-ci.yml`.** Mismos disparadores (`push` a `main` + `pull_request`) y
   mismo patrón `concurrency`/`cancel-in-progress`. Alternativa: un único
   workflow con dos jobs — descartada: `backend-ci.yml` ya existe y su
   cancelación es independiente; unificarlos acoplaría runs y complicaría
   futuras reglas de branch protection.

2. **Descargar Chrome con `browser-actions/setup-chrome@v2` y cablearlo vía
   `CHROME_BIN: ${{ steps.<id>.outputs.chrome-path }}` en el paso de test.**
   La acción no setea `CHROME_BIN` por sí sola (verificado en su README), de
   modo que el cableado explícito es obligatorio. Alternativas: (a) usar el
   Chrome preinstalado del runner — funciona, pero ata la suite a la versión de
   la imagen y el usuario pidió descarga explícita; (b) `karma.conf` propio con
   launcher `ChromeHeadlessNoSandbox` — exige modificar el proyecto, excluido
   por restricción.

3. **`pnpm test --watch=false` por flag de CLI**, sin tocar el script `test`.
   Verificado localmente: el flag se delega correctamente a `ng test` y el run
   termina con código 0 (evita que el paso quede bloqueado en watch).

4. **pnpm vía `pnpm/action-setup@v6` con `package_json_file:
   frontend/package.json`**: la fuente única de la versión es el campo
   `packageManager`, imposible de desincronizar. Node 24 con
   `actions/setup-node@v7` (`cache: pnpm`,
   `cache-dependency-path: frontend/pnpm-lock.yaml`), en ese orden para que la
   caché encuentre pnpm en el PATH. Node 24 porque coincide con el local
   (v24.22.1) y lo soporta Angular 22. Majores verificados el 2026-12-19
   (últimos disponibles en los repos de las acciones), alineados con la
   convención de `backend-ci.yml`.

5. **Job único con los cuatro gates secuenciales** (lint → format → test →
   build) y `defaults.run.working-directory: frontend`. Alternativa: jobs en
   paralelo — descartada: consumes más slots/minutos del free tier y, a este
   tamaño, el fail-fast secuencial basta y deja logs legibles.

6. **Sin filtro por rutas.** Paridad con `backend-ci.yml` y evita la trampa de
   los checks requeridos: un workflow con `paths:` no reporta en PRs que no lo
   activan y puede bloquear merges si se marca como requerido. Se documenta en
   proposal como optimización futura si los minutos apretaran.

7. **Launcher integrado `ChromeHeadlessNoSandbox` vía `--browsers` (aplicado
   el 2026-12-19, tras dos runs fallidos)**: el builder `@angular/build:karma`
   usa por defecto `browsers: ['Chrome']` — *headed*, que exige servidor X
   (localmente hay display; el runner no). Además los runners hosted de GitHub
   (Ubuntu 24.04) deshabilitan los user namespaces sin privilegios vía AppArmor
   y Chrome sin `--no-sandbox` aborta con `No usable sandbox!`. La config
   integrada del builder incluye el custom launcher `ChromeHeadlessNoSandbox`
   (`--no-sandbox --headless --disable-gpu --disable-dev-shm-usage`); se
   selecciona con el flag de CLI público `--browsers` (verificado en el schema
   del builder y en `ng test --help`). Alternativa considerada: wrapper script
   generado en el workflow que añada `--no-sandbox` — se probó en el segundo
   run y resolvió el sandbox, pero Chrome seguía exigiendo X (launcher headed
   por defecto); el launcher integrado resuelve ambos problemas a la vez y sin
   hack. Ninguna de las dos opciones toca archivos del proyecto.

## Risks / Trade-offs

- [Descarga de Chrome por run (~20–40 s, sin caché por defecto)] → aceptable
  dentro de la estimación de 3–5 min; si llegara a molestar, se pinea/cachéa la
  descarga o se vuelve al Chrome preinstalado (cambio solo de workflow).
- [Deriva de versión con `chrome-version: latest`] → la suite se ejercita
  contra el Chrome más reciente; ante un fallo ajeno por cambio del browser se
  puede pinear la versión con el input de la acción (cambio solo de workflow).
- [Error de sandbox de Chrome en el runner] → **materializado el 2026-12-19**
  (primer run: `No usable sandbox!`); mitigación aplicada: launcher integrado
  `ChromeHeadlessNoSandbox` vía `--browsers` (decisión 7), sin cambios en el
  proyecto. El segundo run (wrapper `--no-sandbox`) resolvió el sandbox pero
  Chrome exigía display (launcher headed por defecto del builder).
- [Minutos del free tier] → ~3–5 min/run; a decenas de pushes/mes son
  decenas de minutos frente a los 2.000; mitigaciones ya incorporadas (caché
  pnpm, `cancel-in-progress`).
- [`--frozen-lockfile` falla si el lockfile va desincronizado] → es el
  comportamiento deseado: obliga a actualizar el lockfile en el propio PR.
- [Typos en el YAML que solo se ven en runtime] → validar parseo (`actionlint`
  si está disponible, si no `python3 -c "import yaml; yaml.safe_load(...)"`)
  antes de pushear (task 1.1).

## Migration Plan

Infraestructura puramente aditiva: no hay migración de datos ni pasos de
despliegue. Crear el workflow, validar el YAML, pushear la rama, abrir el PR y
verificar que el run queda verde en GitHub (criterio de aceptación real).
Rollback: eliminar/revertir el archivo del workflow; ningún otro sistema se
ve afectado.

## Open Questions

- ¿Pinear la versión de Chrome en el workflow (`chrome-version`) o dejar
  `latest` indefinidamente? Seguramente diferible: no cambia specs, approach
  ni tasks; se decide tras observar los primeros runs.