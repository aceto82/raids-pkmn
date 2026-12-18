# Tasks

## 1. Migrar los specs que dependen de zone.js

- [x] 1.1 Migrar `gyms.component.spec.ts` de `fakeAsync`/`tick` a `jasmine.clock()` (patrón ya usado en `raid-realtime.service.spec.ts`: `install()` en `beforeEach`, `uninstall()` en `afterEach`, `tick(400)` para el debounce, `fixture.detectChanges()` donde el test renderice); verificar con `pnpm test --include=**/gyms.component.spec.ts` en verde
- [x] 1.2 Alinear `pokemon-search.component.spec.ts`: eliminar el `provideZonelessChangeDetection()` explícito para que herede la config global de la app (Decisión 4 del design); verificar que su spec sigue en verde con `pnpm test`

## 2. Cambiar el provider de change detection y los polyfills

- [x] 2.1 Reemplazar `provideZoneChangeDetection({ eventCoalescing: true })` por `provideZonelessChangeDetection()` en `src/app/app.config.ts`; verificar con `grep -rn "provideZoneChangeDetection" src/` sin resultados y `pnpm build` exitoso
- [x] 2.2 Quitar `zone.js` de los polyfills en `angular.json` (configuración de build, línea ~19, y de test, línea ~87, incluido `zone.js/testing`); verificar con `grep -n "zone.js" angular.json` sin resultados

## 3. Eliminar la dependencia zone.js

- [x] 3.1 Quitar `zone.js` de `package.json` y actualizar el lockfile con `pnpm install`; verificar que zone.js deja de ser dependencia directa (`grep -n "zone.js" package.json` sin resultados) y que `pnpm build` es exitoso con el bundle sin zone.js (las referencias remanentes en `pnpm-lock.yaml` son solo metadata de peer opcional de `@angular/core`, no se resuelven ni se bundlean)

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa `pnpm test` en verde (todos los specs bajo la config zoneless de la app)
- [x] 4.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde (exigencia de AGENTS.md antes de commitear)
- [x] 4.3 Prueba manual de los flujos completos con la app corriendo (login/logout con el usuario de pruebas de Keycloak acordado con el usuario, listado y búsqueda de gimnasios con debounce, formulario y publicación de raid, actualización en vivo por SSE, mapa embebido); verificar que ningún flujo depende de los parches de zone (ningún template que no se actualice, ningún timer que no dispare)

## Workflow follow-up

- Hacer commit único revertible de todo el change (design, Migration Plan paso 5).
- Archivar el change cuando la revisión del proyecto lo autorice (`openspec archive migrate-zoneless`).
- Verificar el resultado archivado.