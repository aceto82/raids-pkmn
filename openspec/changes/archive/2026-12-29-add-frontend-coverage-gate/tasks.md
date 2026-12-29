# Tasks

## 1. Provider y baseline

- [x] 1.1 Revisar el skill `vitest` (`~/.agents/skills/vitest/SKILL.md`) y confirmar la línea de versión del provider con la de `vitest ^5.1.2`
- [x] 1.2 Añadir `@vitest/coverage-v8` como `devDependency` en `frontend/package.json` y actualizar `pnpm-lock.yaml` con `pnpm install` en `frontend/`; verificar que `pnpm install --frozen-lockfile` pasa
- [x] 1.3 Ejecutar `pnpm test --watch=false --coverage` en `frontend/` y registrar el baseline real de cobertura global de líneas (y el resto de métricas) en el PR / resumen de la tarea, inspeccionando que el reporte sea plausible — baseline medido: líneas 96.4% (1690/1753), statements 94.13%, branches 90.35%, functions 88.33%; reporte plausible (los puntos bajos son archivos .html y *.routes.ts)

## 2. Gate en angular.json

- [x] 2.1 Habilitar cobertura en `test.options` de `frontend/angular.json`: `coverage: true`, `coverageThresholds` global de líneas en 80 y `coverageReporters: ["text-summary", "html"]` (sin `perFile` ni `coverageInclude`/`coverageExclude` en este corte)
- [x] 2.2 Añadir `coverage/` a `.gitignore` y verificar que la carpeta de salida generada queda ignorada (`git status` limpio tras correr tests)
- [x] 2.3 (No aplica: el baseline de 1.3 — 96.4% de líneas — supera el umbral de 80% con holgura, no fue necesario añadir tests) Si el baseline de 1.3 está por debajo del 80% de líneas, añadir tests unitarios (priorizando stores, servicios y lógica) hasta alcanzar el umbral y re-ejecutar 1.3; si el hueco es grande, parar y revisar con el usuario antes de bajar el umbral o seguir añadiendo tests

## 3. Verificación

- [x] 3.1 Verificar el gate en verde: `pnpm test --watch=false` en `frontend/` pasa con el umbral activado y el resumen de cobertura visible en la salida
- [x] 3.2 Verificar el gate en rojo: bajar temporalmente el umbral por encima de la cobertura real (o equivalente) y confirmar que la ejecución falla reportando el umbral incumplido; revertir el cambio temporal
- [x] 3.3 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 3.4 Confirmar que `.github/workflows/frontend-ci.yml` no necesita cambios (el gate se evalúa dentro del paso `Test` existente) y, si se tocó algún archivo del workflow, verificarlo antes de cerrar

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
- Verificar que el delta de la spec `frontend-ci` se fusionó en `openspec/specs/frontend-ci/spec.md`.
