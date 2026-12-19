# Proposal: alias-imports-with-base-paths

## Why

El frontend tiene 88 imports relativos entre directorios (55 de ellos `../../`, 24 de un nivel y 9 de tres niveles), además de 53 imports `./` al propio directorio. Los `../../` hacen que la legibilidad dependa de la profundidad del archivo y que mover un archivo rompa los imports que apuntan a él. Un alias de ruta (tsconfig `paths`) hace los imports independientes de la profundidad, estables al refactorizar y consistentes con las convenciones ya establecidas del proyecto.

## What Changes

- **`frontend/tsconfig.json`**: añadir `compilerOptions.paths` con tres aliases (sin `baseUrl`; TS 6.0 + `moduleResolution: bundler` resuelven `paths` relativo al tsconfig):
  - `@app/*` → `src/app/*` (modelos, servicios, stores, assets)
  - `@comp/*` → `src/app/component/*` (componentes)
  - `@env/*` → `src/environments/*` (entornos, que vive fuera de `src/app`)
- **Reescritura mecánica** de los 88 imports relativos cruzados para usar los aliases:
  - imports a `src/app/component/**` → `@comp/**`
  - imports a `src/app/{models,service,store,assets}/**` → `@app/**`
  - imports a `src/environments/**` → `@env/**`
  - los imports `./` al propio directorio **se conservan** (son idiomáticos).
- **Codificación de la convención**: una línea en la regla de convenciones frontend de `AGENTS.md` (los imports cruzados usan los aliases, no `../`). Opcionalmente, regla de lint `no-relative-parent-imports` (eslint-plugin-import) para que no vuelvan a entrar imports `../` cruzados.
- **Sin BREAKING**: no cambia comportamiento en runtime; los aliases son azúcar de resolución. La API, los contratos y el build público no cambian.

## Capabilities

Este change es un **refactor de convención sin cambio de comportamiento** (los aliases resuelven a los mismos módulos; no hay requisito observable nuevo). La spec `frontend` es puramente de comportamiento, por lo que **no lleva delta de spec** (`skip_specs: true`), coherente con el change de refactor puro `decouple-raid-service`. La convención de aliases se codifica en `AGENTS.md` (regla de convenciones frontend), que es donde el proyecto ya registra las convenciones de código.

### Modified Capabilities

(ninguna — `skip_specs: true`)

### New Capabilities

(ninguna)

### Removed Capabilities

(ninguna)

## Impact

- **Código afectado**: `frontend/tsconfig.json` (paths) y ~88 instrucciones `import` repartidas por `src/app/**` y `src/**/*.spec.ts`.
- **Herramientas**: el builder `@angular/build` (Vite) y el runner de tests (karma) resuelven los `paths` de tsconfig; se verifica con `ng build`, `ng test` y `tsc --noEmit`. ESLint (flat config, sin `eslint-plugin-import`) no exige configuración extra para resolver los aliases; la regla `no-relative-parent-imports` es opcional y añadiría `eslint-plugin-import`.
- **Documentación**: línea en la regla de convenciones frontend de `AGENTS.md` (opcional).
- **Riesgo bajo**: la reescritura es mecánica y el compilador/builder caza cualquier import omitido o mal mapeado (falla de resolución en build/test).