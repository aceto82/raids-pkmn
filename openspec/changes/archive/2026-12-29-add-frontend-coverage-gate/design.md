# Design

## Context

El builder de tests es `@angular/build:unit-test` (Vitest 5 sobre `jsdom`, sin browser), configurado en `frontend/angular.json` con solo `tsConfig` y `setupFiles`. Su schema soporta nativamente `coverage`, `coverageThresholds` (métricas `statements`/`branches`/`functions`/`lines`, flag `perFile`) y `coverageReporters`, y el executor marca el run como fallido cuando Vitest sale con código 1 por umbrales incumplidos. El workflow `.github/workflows/frontend-ci.yml` ejecuta `pnpm test --watch=false` sin pasos extra.

Verificado empíricamente: con `coverage` activado, el builder aborta antes de correr tests porque ningún provider está instalado — `@vitest/coverage-v8` y `@vitest/coverage-istanbul` solo existen como peers opcionales de `@angular/build` en el lockfile y pnpm no los hoistea al proyecto. Por tanto, instalar el provider es requisito previo a cualquier medición: hoy la cobertura actual es desconocida.

El backend ya tiene el patrón de referencia: el gate JaCoCo vive en `backend/pom.xml` (fase `test`), se cumple con `mvn test` local y en CI sin pasos extra. Este design replica ese patrón en el frontend.

## Goals / Non-Goals

**Goals:**

- Que `pnpm test` (local y CI) genere un reporte de cobertura y falle si la cobertura global de líneas cae por debajo del 80%.
- Que el gate viva en la configuración versionada del proyecto, no en un paso extra del workflow.
- Medir la cobertura real antes de fijar el umbral, para no partir CI en rojo por un número a ciegas.

**Non-Goals:**

- Umbrales por archivo (`perFile: true`) ni por métricas de ramas/funciones/statement: ratchet futuro una vez conocido el baseline.
- Subir el reporte de cobertura como artefacto de CI, dashboards ni badges.
- Añadir tests más allá de los necesarios para alcanzar el umbral de líneas si el baseline queda por debajo.
- Cambios en el backend, en la API o en el comportamiento de la aplicación.

## Decisions

### 1. Provider: solo `@vitest/coverage-v8` como `devDependency`

El código del builder (`determineCoverageProvider` en `runners/vitest/plugins.js`) auto-selecciona el provider según lo instalado: con tests no-browser (jsdom) y solo `coverage-v8` presente, elige `v8`; si solo estuviera istanbul, elegiría istanbul. Instalar únicamente `v8` (misma línea de versión que `vitest ^5.1.2`) da un provider determinista sin archivo de configuración adicional.

Alternativa descartada: `@vitest/coverage-istanbul`. También funcionaría, pero no aporta nada en este setup (sin browser, sin necesidad de remapping CDP) y dejar ambos instalados solo añade superficie. Alternativa descartada: un `vitest.config.*` / `runnerConfig` — el builder ya expone todo lo necesario vía `angular.json`, y un archivo de runner podría pisar defaults del builder.

### 2. Gate en `angular.json` (`test.options`), no en CI ni en un flag

`coverage: true`, `coverageThresholds: { lines: 80 }` (global, `perFile` sin activar) y `coverageReporters: ["text-summary", "html"]` van en `test.options` del target `test`. Así el gate se cumple con `pnpm test` local y en el paso `Test` de CI sin tocar el workflow — paridad exacta con el gate JaCoCo en el `pom`.

Alternativa descartada: gate solo-CI (`--coverage` en el workflow o una `configurations.coverage` con `--configuration=coverage`). Divergiría del patrón backend, dejaría al desarrollador sin feedback local y añadiría superficie al workflow. En modo watch local el umbral se evalúa por ejecución sin bloquear el watch; eso es aceptable porque el gate vinculante es la ejecución supervisada `--watch=false` de CI.

### 3. Medir el baseline antes de fijar el umbral

La primera tarea de implementación instala el provider y ejecuta la suite con cobertura para registrar el baseline real. Si el baseline ya supera el 80% de líneas, el umbral se fija en 80% y listo. Si queda por debajo, se añaden tests (priorizando stores, servicios y lógica de dominio del frontend) hasta alcanzarlo; no se baja el umbral de la spec en silencio — si el hueco es grande, se para y se revisa con el usuario antes de seguir.

### 4. Sin `coverageInclude` / `coverageExclude` en el primer corte

Se parten de los defaults de Vitest (excluye specs, `node_modules`, etc.). Excluir a mano `main.ts`, `app.config`, environments o `test-setup.ts` para inflar el porcentaje es una tentación que se evita: solo se reconsidera si la medición muestra que un archivo no testeable por diseño (p. ej. bootstrap) arrastra el global por debajo del umbral, y entonces se documenta la exclusión y su motivo.

## Risks / Trade-offs

- [Baseline real por debajo del 80%] → El primer run con gate partiría CI en rojo. Mitigación: medir antes de fijar el umbral (decisión 3) y añadir tests para el hueco, o parar y revisar con el usuario.
- [La instrumentación de cobertura ralentiza la suite] → Aceptable: la suite corre en un solo proceso Node sobre jsdom; se observa el tiempo en la primera ejecución y solo se actúa si el delta es llamativo.
- [El reporte v8 sobre builds de Angular puede ser impreciso en algún archivo] → El builder ya hace remapping de sourcemaps para el provider; la primera ejecución debe inspeccionar el reporte y descartar anomalías evidentes antes de dar por bueno el umbral.
- [Umbral global sin `perFile` permite que un archivo nuevo nazca sin tests mientras el global aguanta] → Limitación conocida y aceptada en este corte (misma filosofía que el bundle global de JaCoCo); el ratchet por archivo queda para un change posterior.

## Migration Plan

Sin migración de datos ni despliegue: cambio de configuración y dependencia. La carpeta de salida `coverage/` (default de Vitest) se añade a `.gitignore` como parte del cambio. Rollback: revertir las opciones de `test` en `angular.json` y retirar la `devDependency` (y su lockfile) vuelve al estado actual.
