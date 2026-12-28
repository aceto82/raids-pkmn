# Proposal

## Why

La revisión frontend del 2026-12-26 cerró todos los hallazgos P1 y la mayor parte
del P2 (duplicaciones, `effect()`, servicios pre-signals, accesibilidad por
teclado), pero deja cuatro puntos menores sin resolver que siguen incumpliendo
convenciones del repo o dejan protección sin activar: dos componentes conservan
su template inline (la convención es externalizar a `.html`), los budgets
`initial` de `angular.json` (1 MB warning / 2.5 MB error) quedan muy por encima
del tamaño real medido del build de producción (548.63 kB) y por tanto no
protegen contra regresiones, las rutas lazy no se precargan (la primera
navegación a `/raids` paga la descarga de su chunk), y los specs de los listados
son grandes y duplicados (`raids.component.spec.ts` 785 líneas,
`gyms.component.spec.ts` 478) sin factories compartidas ni cobertura
automatizada de accesibilidad (axe) en la suite e2e.

## What Changes

- Externalizar los templates inline de `GymMapPickerComponent` y
  `NearbyGymsMapComponent` a archivos `.html` colocalizados (el change
  `externalize-inline-templates-styles` los dejó fuera por ser de una línea;
  la convención del repo es externalizar).
- Ajustar los budgets `initial` de `angular.json` con base en el build de
  producción medido (548.63 kB raw): `maximumWarning` 750 kB y
  `maximumError` 1 MB. `anyComponentStyle` (3 kB / 4 kB) se mantiene como
  guarda de regresión.
- Añadir una estrategia de preloading en `provideRouter` que precargue las
  rutas lazy principales (`/` y `/raids`) después del render inicial, sin
  bloquear el primer paint y sin arrastrar las rutas guardadas (`/formato`,
  `/mios`, `/admin`) ni sus chunks.
- Extraer factories compartidas de test (builders de `Raid`/`Gym`, respuestas
  de página y helpers de `TestBed`) para los specs de los listados, y adoptar
  harnesses de Material donde sustituyan selectores frágiles.
- Añadir escaneos de accesibilidad con axe a la suite e2e (`@axe-core/playwright`)
  sobre las páginas principales, haciendo fallar el test ante violaciones de
  impacto `serious` o `critical` (gate estándar; las menores se reportan pero
  no bloquean).

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `e2e-testing`: nuevo requisito — la suite e2e SHALL verificar con axe que las
  páginas principales de la aplicación no reportan violaciones de accesibilidad
  de impacto `serious` o `critical`.

## Impact

- **Frontend**: `gym-map-picker.component.ts` (+ `.html` nuevo),
  `nearby-gyms-map.component.ts` (+ `.html` nuevo), `app.config.ts` y nueva
  estrategia de preloading, `angular.json` (budgets), specs de listados y nueva
  factoría compartida de test.
- **E2E**: suite Playwright con la dependencia nueva `@axe-core/playwright` en
  `e2e/`.
- Sin cambios de backend ni de API. Sin cambios de comportamiento visible para
  el usuario: mismo markup, mismas rutas; el preloading solo anticipa descargas.