# Tasks

## 1. Core y shared (hojas sin dependencias de features)

- [x] 1.1 Mover `service/auth.interceptor.ts`, `service/credentials.interceptor.ts` y `service/auth-navigation.service.ts` (con sus specs) a `core/http/` y actualizar los imports relativos internos; verificar con `pnpm test` y `pnpm build` en verde
- [x] 1.2 Mover `service/theme.service.ts` (con su spec) a `core/theme/` y actualizar sus imports; verificar con `pnpm test` y `pnpm build` en verde
- [x] 1.3 Mover `service/raid-realtime.service.ts` (con su spec) a `core/realtime/` y actualizar sus imports; verificar con `pnpm test` y `pnpm build` en verde
- [x] 1.4 Mover `component/shared/{list-state,pager,type-pill}/` a `shared/ui/` (con sus specs) y actualizar los imports de `type-pill` a `pokemon-type-colors`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 1.5 Extraer `buildOsmEmbedUrl` de `service/format.service.ts` a `shared/utils/osm.ts` y mover `models/pokemon-type-colors.ts` (con su spec) a `shared/utils/`; verificar que `shared/` no importe de `features/` ni de `service/` y con `pnpm test` y `pnpm build` en verde

## 2. Features sin dependencias cruzadas: gyms, levels y pokemons

- [x] 2.1 Mover `component/gyms/` (incl. `gym-card/`), `service/gyms.service.ts`, `store/gyms-list.store.ts` y `models/gym.ts` (con specs) a `features/gyms/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 2.2 Mover `service/gym-selection.service.ts` (con su spec) a `features/gyms/` y crear `features/gyms/gyms.routes.ts` con la ruta `""`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 2.3 Mover `service/level.service.ts` (con su spec) y `models/level.ts` a `features/levels/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 2.4 Mover `component/pokemon-search/`, `service/pokemons.service.ts` y `models/pokemon.ts` (con specs) a `features/pokemons/`; verificar con `pnpm test` y `pnpm build` en verde

## 3. Feature raids

- [x] 3.1 Mover `component/raids/` (incl. `raid-card/` y `raid-map-modal`), `service/raids.service.ts`, `store/raid-list.store.ts` y `models/raid.ts` (con specs) a `features/raids/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 3.2 Crear `features/raids/raids.routes.ts` con la ruta `raids` y actualizar el import de `buildOsmEmbedUrl` en `raid-map-modal` a `shared/utils/osm`; verificar con `pnpm test` y `pnpm build` en verde

## 4. Feature raid-form

- [x] 4.1 Renombrar `component/gym/` a `features/raid-form/` (componente `GymComponent` → `RaidFormComponent`) y mover `gym-selected.guard.ts` (con su spec) a `features/raid-form/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 4.2 Mover `service/format.service.ts` (sin `buildOsmEmbedUrl`) y `models/raid-form.ts` a `features/raid-form/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 4.3 Crear `features/raid-form/raid-form.routes.ts` con la ruta `formato` protegida por `gymSelectedGuard`; verificar con `pnpm test` y `pnpm build` en verde

## 5. Shell y composición de rutas

- [x] 5.1 Mover `component/header/` a `shell/header/` y `app.component.ts` (con su spec) a `shell/`; verificar con `pnpm test` y `pnpm build` en verde
- [x] 5.2 Reescribir `app.routes.ts` como composición lazy de `features/*/*.routes.ts` (rutas `""`, `formato` y `raids` sin cambios) y actualizar `app.config.ts` para importar los interceptors desde `core/http/`; verificar con `pnpm test` y `pnpm build` en verde

## 6. Assets

- [x] 6.1 Mover `src/app/assets/type-icons/*.svg` a `src/assets/type-icons/` y cambiar el `input` de `angular.json` de `src/app/assets` a `src/assets` en `build` y `test`; verificar que `pnpm build` copie los SVG a `dist/<app>/assets/type-icons/` y que `typeIconUrl()` siga devolviendo `assets/type-icons/<tipo>.svg`

## 7. Aliases y verificación final

- [x] 7.1 Actualizar `tsconfig.json`: eliminar `@comp/*` e introducir `@core/*`, `@features/*` y `@shared/*`; verificar con búsqueda global que no quede ningún `@comp/` y que no haya barrels (`index.ts`) nuevos
- [x] 7.2 Reescribir las importaciones afectadas por los nuevos aliases y ejecutar `pnpm format` y `pnpm lint` en `frontend/`; verificar que ambos queden en verde
- [x] 7.3 Ejecutar la verificación final integrada: `pnpm test`, `pnpm lint`, `pnpm format:check` y `pnpm build` en `frontend/` todos en verde, y confirmar que no quedan carpetas vacías (`component/`, `service/`, `models/`, `store/`) ni imports de `features/` desde `core/` o `shared/`

## Workflow follow-up

- Implementar este change solo tras salir de explore mode, siguiendo el orden de los grupos.
- Archivar el change una vez completadas las tareas y verificada la migración.
