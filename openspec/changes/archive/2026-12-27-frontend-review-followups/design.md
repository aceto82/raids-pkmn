# Design

## Context

Ver `proposal.md` — Why. Estado actual relevante (verificado en código):

- `GymMapPickerComponent` y `NearbyGymsMapComponent` conservan su template como
  string inline de una línea (`'<div #mapContainer ...></div>'`); el resto de
  componentes del repo ya usa `templateUrl`/`styleUrl` (change
  `externalize-inline-templates-styles`).
- `angular.json` define budgets `initial` de 1 MB warning / 2.5 MB error; el
  build de producción medido el 2026-12-27 da **548.63 kB raw / 130.58 kB
  transfer** en el total inicial, y `anyComponentStyle` 3 kB / 4 kB ya actúa
  como guarda (raid-card quedó dentro tras la consolidación previa).
- `app.config.ts` registra `provideRouter(routes)` sin estrategia de
  preloading. Las rutas lazy son: `''` (gimnasios, ruta inicial), `formato`
  (raid-form, guard `gymSelectedGuard`), `raids`, y las hijas de gimnasios
  `nuevo`, `mios` y `admin` (esta última con `adminGuard`).
- `raids.component.spec.ts` (785 líneas) y `gyms.component.spec.ts` (478)
  construyen fixtures Raid/Gym/página a mano y usan selectores CSS frágiles;
  no hay factoría compartida ni harnesses de Material.
- La suite e2e (Playwright, `e2e/`) tiene `keyboard-a11y.spec.ts` pero ningún
  escaneo axe; `e2e/package.json` no incluye `@axe-core/playwright`.

## Goals / Non-Goals

**Goals:**

- Cumplir la convención de externalización en los dos componentes restantes.
- Convertir los budgets en una guarda real con base medida.
- Anticipar la descarga de las rutas lazy principales sin penalizar a usuarios
  que nunca las visitan.
- Reducir duplicación y fragilidad en los dos specs de listados.
- Activar cobertura axe automatizada en la suite e2e.

**Non-Goals:**

- No se introduce `@defer` en templates: el diferimiento por bloque no aporta
  sobre el preloading a nivel de ruta en esta app (los componentes lazy ya son
  la unidad de carga).
- No se tocan specs de backend ni contratos de API.
- No se reescriben los specs de listados completos (solo factoría + harnesses
  donde sustituyan selectores frágiles); la partición en specs más pequeños
  queda fuera de alcance.

## Decisions

### D1. Externalizar los dos templates inline restantes a `.html`

Mover el string de una línea de `GymMapPickerComponent` y
`NearbyGymsMapComponent` a `gym-map-picker.component.html` y
`nearby-gyms-map.component.html`, conmutando a `templateUrl`. Markup idéntico
byte a byte (mismo `#mapContainer`, `role="region"` y `aria-label`), por lo que
no hay cambio de comportamiento ni de spec. Alternativa descartada: dejarlos
inline por ser triviales — la convención del repo y el propio informe piden
externalizar, y mantener dos outliers invites a la inconsistencia.

### D2. Budgets `initial` ajustados a la medición (750 kB / 1 MB)

Fijar `maximumWarning: 750kB` y `maximumError: 1MB` sobre el tamaño raw medido
de 548.63 kB: el warning deja ~37 % de headroom y el error ~82 %, suficiente
para crecer sin falsos positivos y lo bastante apretado para fallar ante una
regresión grave (p. ej. Leaflet colándose en el bundle inicial). `anyComponentStyle`
(3 kB / 4 kB) se mantiene intacto. Alternativa descartada: budgets por
transfer size — el build ya reporta ambos y la guarda útil para regresiones es
la del raw, que es la métrica por defecto de los budgets.

### D3. Preloading con estrategia propia que salta las rutas guardadas

Registrar `withPreloading(...)` con una estrategia propia que precarga las
rutas lazy **sin guard** (`raids`, `nuevo`, `mios`) tras la navegación inicial
y omite `admin` (protegida por `adminGuard`) y `formato` (protegida por
`gymSelectedGuard`). Justificación: `PreloadAllModules` bajaría también los
chunks de admin y formulario para usuarios que nunca pueden entrar ahí (los
guards los redirigen), desperdiciando ancho de banda en el arranque; una
estrategia propia mantiene la regla "precarga todo lo alcanzable sin sesión
adicional" de forma explícita y testeable. `@defer` se descarta por no aplicar
a carga a nivel de ruta. La precarga no debe bloquear ni fallar el arranque:
los errores de preload se tragan y se loguean.

### D4. Factoría compartida de test en los dos specs (harnesses descartados)

Crear `src/app/testing/factories.ts` con builders `buildRaid`, `buildRaidPage`,
`buildGym`, `buildGymPage` (overrides parciales por parámetro) y refactorizar
`raids.component.spec.ts` y `gyms.component.spec.ts` para usarlos, eliminando
los fixtures literales duplicados.

Los harnesses de Material/CDK quedaron **descartados** tras verificación
empírica (2026-12-27, sobre `raids.component.spec.ts`): en el setup zoneless
del repo (`provideZonelessChangeDetection` con CD manual en tests)
`TestbedHarnessEnvironment` se bloquea — `fixture.whenStable()` resuelve pero
`loader.getHarness()`/`getAllHarnesses()` nunca completa, porque su
estabilización espera una notificación de change-detection que el scheduler
zoneless no emite mientras el test hace CD manual (timeout de 5 s por test).
Se conservan por tanto los selectores DOM existentes
(`mat-mdc-select-disabled`, `#…-nearby input`, `mat-spinner`), que son el DOM
que Material expone públicamente, y los selectores de elementos propios
(`app-raid-card`, ids) se conservan igual. Alternativa descartada: factoría
única global con helpers de TestBed — sobre-ingeniería para dos specs; los
builders cubren la duplicación real (modelos y páginas).

### D5. Axe en e2e con gate `serious`/`critical`

Añadir `@axe-core/playwright` a `e2e/package.json` y un spec
`e2e/tests/a11y-axe.spec.ts` que recorre las páginas principales (inicio con
lista de gimnasios, `/raids` y `/nuevo`), ejecuta `AxeBuilder(page).analyze()`
y falla solo ante violaciones de impacto `serious` o `critical`; las `minor`/
`moderate` se anotan como advertencia (`test.info().annotations`) sin fallar.
Se reutiliza el `storageState` de la sesión de prueba existente. El gate por
impacto (en vez de cero violaciones) evita arrastrar al change arreglos de
estilo menores ajenos a su alcance; el spec delta lo refleja.

## Risks / Trade-offs

- [Axe encuentra violaciones `serious`/`critical` preexistentes] → Se arreglan
  dentro del change si son acotadas (markup/aria); si requieren rediseño, se
  registra como change propio y el spec axe queda en skip documentado hasta
  entonces. No se relaja el gate a conveniencia.
- [La precarga compite con el render inicial y empeora métricas de arranque]
  → La estrategia corre tras la navegación inicial y los chunks precargados son
  pequeños (~110 kB raw en total); se verifica con `pnpm build` que el bundle
  inicial no crece (la precarga no forma parte del graph inicial).
- [El refactor de los dos specs grandes introduce regresiones sutiles] → Los
  aserciones existentes se conservan; `pnpm test` completo en verde es criterio
  de cierre (grupo 6 de tasks).
- [Apretar los budgets rompe el build de CI por crecimiento legítimo] → Es el
  comportamiento deseado de la guarda; el headroom medido (37 % al warning)
  cubre iteraciones menores sin ruido.

## Migration Plan

Sin despliegue ni datos: cambios solo de frontend y e2e. Rollback = revert de
los commits del change. La dependencia nueva `@axe-core/playwright` queda en
`e2e/package.json` + lockfile; el CI e2e existente la instalará con
`--frozen-lockfile`.

## Open Questions

- Lista definitiva de páginas a escanear con axe (hoy: inicio, `/raids`,
  `/nuevo`): puede ampliarse con `/mios` o el panel admin en un change futuro
  sin alterar el enfoque.