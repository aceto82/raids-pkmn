# Tasks

## 1. Ajustes de consistencia en el frontend

- [x] 1.1 Añadir `changeDetection: ChangeDetectionStrategy.OnPush` al decorador `@Component` de `frontend/src/app/app.component.ts` (importar `ChangeDetectionStrategy` desde `@angular/core`), alineándolo con los otros 11 componentes.
- [x] 1.2 En `frontend/src/app/service/format.service.ts`, separar `RaidFormData` de la línea 5: `import type { RaidFormData } from '@app/models/raid-form';` y dejar `import { GYM_COLOR_EMOJI, WEATHER_BOOST_ICONS } from '@app/models/raid-form';` para los valores.

## 2. Verificación

- [x] 2.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde (`pnpm format:check`).
- [x] 2.2 Ejecutar los tests unitarios del frontend (`pnpm test` o el script equivalente) y verificar que `app.component.spec.ts` y los tests de `format.service` pasan.
