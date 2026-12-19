# Tasks

## 1. Workflow de CI del frontend

- [x] 1.1 Crear `.github/workflows/frontend-ci.yml` con la configuración acordada (design decisiones 1–6): job único en `ubuntu-latest` con `defaults.run.working-directory: frontend`; disparadores `push` a `main` y `pull_request`; `concurrency` con `cancel-in-progress: true`; pasos: `actions/checkout@v6`, `pnpm/action-setup@v6` con `package_json_file: frontend/package.json`, `actions/setup-node@v7` (Node 24, `cache: pnpm`, `cache-dependency-path: frontend/pnpm-lock.yaml`), `browser-actions/setup-chrome@v2` con `id` propio, `pnpm install --frozen-lockfile`, `pnpm lint`, `pnpm format:check`, `pnpm test --watch=false` con `CHROME_BIN` tomado del output `chrome-path` de la acción de Chrome, y `pnpm build`; comentarios en español al estilo de `backend-ci.yml`; verificar que el YAML parsea (`actionlint` si está disponible, si no `python3 -c "import yaml; yaml.safe_load(...)"`)

## 2. Verificación en GitHub

- [x] 2.1 Pushear la rama del change y abrir un PR contra `main`; verificar que el workflow se ejecuta y deja los cuatro gates en verde en el runner (en particular `ChromeHeadless` con el browser descargado cableado vía `CHROME_BIN`) y que la duración queda en la estimación de ~3–5 min; si el browser fallara por sandbox en el runner, aplicar el wrapper `--no-sandbox` dentro del workflow (design decisión 7, sin tocar archivos del proyecto) y re-verificar hasta verde

## Workflow follow-up

- Archivar el change (`openspec archive`) cuando se cumplan los requisitos de revisión del proyecto; el sync creará el spec principal `frontend-ci`.
- Verificar el resultado archivado (specs actualizados en `openspec/specs/frontend-ci/`).
- Si los minutos del free tier llegaran a apretar, evaluar el filtro por rutas (`paths: frontend/**`) como optimización futura (design decisión 6).