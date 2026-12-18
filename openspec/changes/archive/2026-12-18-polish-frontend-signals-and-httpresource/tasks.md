# Tasks

## 1. Memoización de helpers en templates

- [x] 1.1 Convertir `spriteUrl()` de `RaidCardComponent` a `computed` (mismo fallback `null` y `bypassSecurityTrustResourceUrl`); verificar que `raid-card` renderiza sprite/fallback igual y que sus specs pasan (`pnpm test` en `frontend/`).
- [x] 1.2 Reemplazar el método `typeIcon(t)` de `GymComponent` por un `computed` derivado de los tipos del jefe seleccionado (decisión 2 de design.md); verificar que el watermark del header renderiza la misma URL y que `gym.component.spec.ts` pasa.

## 2. Evaluación de httpResource en PokemonSearchComponent

- [x] 2.1 Migrar la búsqueda de `PokemonSearchComponent` a `httpResource()` manteniendo debounce 300 ms, empty state, error state y reset al seleccionar opción; criterio de aceptación (decisión 3 de design.md): `pokemon-search.component.spec.ts` en verde sin perder cobertura de comportamiento. Si la migración exige workarounds, revertir y documentar la decisión en el commit/message.
- [x] 2.2 Actualizar `pokemon-search.component.spec.ts` al mecanismo final (resource o pipe actual) y verificar que todos los specs del componente pasan, incluido el caso de race condition (respuesta vieja no sobrescribe la nueva).

## 3. Verificación integral

- [x] 3.1 Ejecutar la suite completa del frontend (`pnpm test`) y verificar que pasa en verde sin regresiones.
- [x] 3.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde (requisito de AGENTS.md antes de commitear).