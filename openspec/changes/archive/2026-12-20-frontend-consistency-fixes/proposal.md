# Proposal

## Why

La revisión de código del 2026-12-20 (`revisiones/2026-12-20-informe-revision.md`) dejó dos
hallazgos de prioridad baja en el frontend que rompen la consistencia con las convenciones
establecidas del proyecto: `AppComponent` es el único de los 12 componentes que no usa
`ChangeDetectionStrategy.OnPush`, y `format.service.ts` importa el tipo `RaidFormData` dentro
de un import mixto de valores, en vez de usar `import type` como exige la convención de imports.

No hay impacto funcional: ambos son ajustes de consistencia/cosméticos, pero dejarlos abiertos
mantiene el frontend con deudas conocidas frente a sus propias convenciones.

## What Changes

- Añadir `changeDetection: ChangeDetectionStrategy.OnPush` al `@Component` de
  `frontend/src/app/app.component.ts`, alineándolo con los otros 11 componentes.
- Separar `RaidFormData` a un `import type` propio en
  `frontend/src/app/service/format.service.ts` (la línea 5 mezcla el tipo `RaidFormData` con
  los valores `GYM_COLOR_EMOJI` y `WEATHER_BOOST_ICONS`; `Gym` y `Level` ya están correctos).
- Sin cambios de comportamiento, de API ni de dependencias.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

Ninguna: no cambian requisitos a nivel de spec (es un refactor de consistencia interna; los
specs de `frontend` no cubren estrategias de change detection ni estilos de import). Este
change se marca con `skip_specs: true`.

## Impact

- **Código**: `frontend/src/app/app.component.ts` (1 línea + import) y
  `frontend/src/app/service/format.service.ts` (reorganización de imports).
- **Tests**: `app.component.spec.ts` no se ve afectado (solo comprueba estructura del DOM);
  los tests de `format.service` no se ven afectados (los tipos se borran en compilación).
- **Riesgo**: mínimo. La plantilla de `AppComponent` es estática (sin bindings a signals ni
  eventos) y la activación de rutas no depende del change detection del componente padre;
  bajo zoneless el cambio es puramente de consistencia.
- **Verificación**: `pnpm format`, `pnpm lint` y tests unitarios del frontend en verde.
