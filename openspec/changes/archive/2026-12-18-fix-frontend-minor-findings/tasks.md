# Tasks

## 1. Helper compartido de mapa OSM (D1)

- [x] 1.1 Añadir `buildOsmEmbedUrl(latitude: number, longitude: number): string` en `frontend/src/app/service/format.service.ts`, junto a `buildMapUrl`, con sus tests puros en `format.service.spec.ts` (bbox esperado, marcador, `layer=transportmap`); verificar: `pnpm test` con los nuevos casos en verde.
- [x] 1.2 Sustituir la lógica local `mapUrl` de `gym.component.ts` y `raid-map-modal.component.ts` por el helper, eliminando el `delta = 0.005` duplicado; verificar: specs existentes de ambos componentes en verde y `grep -rn "0.005" frontend/src` sin resultados.

## 2. Archivos muertos (P4)

- [x] 2.1 Eliminar `frontend/src/styles/theme-light.scss` y `frontend/src/main.css`; verificar: `pnpm build` en verde y `grep -rn "theme-light\|main.css" frontend/src frontend/angular.json` sin resultados.

## 3. Convenciones Angular 22 (D2, D3, D7)

- [x] 3.1 Reemplazar `@ViewChild('searchInput', { static: true })` por signal query `viewChild<ElementRef<HTMLInputElement>>('searchInput')` en `gyms.component.ts`, pasada a `private`; verificar: specs de `gyms.component` en verde (el atajo Ctrl/⌘+K sigue enfocando la búsqueda).
- [x] 3.2 Convertir a `import type` las importaciones que solo aportan tipos/interfaces (modelos `Gym`, `Level`, `Pokemon`, `Raid`, `GymColor`, etc.) en componentes y servicios; verificar: `pnpm build` y `pnpm lint` en verde (ningún import mixto tipo+valor convertido).
- [x] 3.3 (Cosmético) Decidir el badge ⌘/Ctrl con `navigator.userAgentData?.platform === 'macOS'` con fallback al regex actual sobre `navigator.userAgent`; verificar: badge sin cambios en macOS y resto de plataformas (spec de `gyms.component` en verde).

## 4. Higiene de tests (D4, D5)

- [x] 4.1 Añadir `resetNavigateToLogin()` en `auth.interceptor.ts` (restaura el default `window.location.href`) y llamarlo en `afterEach` de `auth.interceptor.spec.ts`; verificar: suite en verde y la variable de módulo queda con el default tras el spec (sin fuga a otros suites).
- [x] 4.2 Eliminar en `gym.component.spec.ts` los `as never` innecesarios (objetos que ya encajan con su interfaz, p. ej. el `Pokemon` de `onPokemonSelected`); conservar los casts intencionales de validadores expresados como `as unknown as number` con comentario; verificar: `pnpm test` en verde con `strict` sin errores de tipo.

## 5. Specs de unidades sin cobertura (D6)

- [x] 5.1 Crear `gym-selected.guard.spec.ts` cubriendo ambas ramas (sin gimnasio seleccionado → `router.navigate(['/'])`; con gimnasio → `true`); verificar: spec en verde (unidad crítica de navegación).
- [x] 5.2 Crear `credentials.interceptor.spec.ts` verificando que la petición clonada lleva `withCredentials: true`; verificar: spec en verde.
- [x] 5.3 Crear `gyms.service.spec.ts` y `pokemons.service.spec.ts` testeando los descriptores `HttpResourceRequest` (url y params, con y sin búsqueda/ciudad/paginación) como funciones puras; verificar: specs en verde.
- [x] 5.4 Crear `gym-selection.service.spec.ts` (`select`/`clear` sobre la signal); verificar: spec en verde.
- [x] 5.5 Crear `theme.service.spec.ts` (tema inicial desde `prefers-color-scheme` con `matchMedia` mockeado, `toggle`/`set` y `color-scheme` aplicado en `document.documentElement`); verificar: spec en verde.
- [x] 5.6 Crear `app.component.spec.ts` (render de header y `router-outlet`, con `RaidRealtimeService` mockeado para no abrir EventSource); verificar: spec en verde.

## 6. Verificación de integración

- [x] 6.1 Ejecutar `pnpm test` completo en `frontend/`; verificar: todos los suites en verde, sin fugas ni warnings nuevos.
- [x] 6.2 Ejecutar `pnpm lint` y `pnpm format:check` en `frontend/`; verificar: ambos en verde (regla de AGENTS.md antes de commitear).
- [x] 6.3 Ejecutar `pnpm build` en `frontend/`; verificar: build de producción en verde dentro de los bundle budgets.

## Workflow follow-up

- Corregir el informe `revisiones/2026-12-16-informe-revision-consolidado.md`: marcar P9 (tsconfig legacy) como erróneo y los puntos ya resueltos (P2, P3, P7b, parte de P8).
- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
