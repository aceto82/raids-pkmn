# Tasks

## 1. RaidListStore

- [x] 1.1 Crear `frontend/src/app/store/raid-list.store.ts` con `signalStore({ providedIn: 'root' }, withEntities<Raid>(), withMethods(...))` y los métodos del design D1 (`setCollection`, `applyAttendance`, `upsertRaid`, `removeRaid`, `reset`); verificar que `pnpm build` compila sin errores.
- [x] 1.2 Crear `frontend/src/app/store/raid-list.store.spec.ts` cubriendo cada método (reemplazo de colección conservando orden, actualización parcial de asistencia, upsert de raid completa, borrado por id, reset); verificar que `pnpm test` pasa la spec del store.

## 2. Migración de RaidsComponent

- [x] 2.1 Retirar la señal local `raids` y conectar el store: `setCollection(page.content)` al resolver el recurso (sustituye al `effect` actual), `reset()` en `ngOnInit` (D3) y computeds `loading`/`error` adaptados (D7); verificar que `raids.component.spec.ts` compila y los escenarios de listado/paginación pasan.
- [x] 2.2 Migrar `onRealtimeEvent` a operaciones de entidad: `applyAttendance` para `raid_attendance_changed`, `removeRaid` para `raid_deleted`, `raid_created` mantiene `reload()` (D6); verificar que los escenarios SSE de `raids.component.spec.ts` (cambio de conteo, borrado, raid nueva) pasan.
- [x] 2.3 Migrar `toggleConfirm` al flujo optimista del design D4 (snapshot → `updateEntity` → `upsertRaid` al resolver / restauración por entidad al fallar), manteniendo `pendingToggles` en el componente; verificar que los escenarios de confirmación optimista y rollback por error pasan.
- [x] 2.4 Migrar `deleteRaid` al flujo del design D5 (snapshot de `entities()` → `removeEntity` → `setAllEntities(previous)` al fallar, restaurando el orden original); verificar que los escenarios de borrado optimista y restauración ante error pasan.

## 3. Verificación integral

- [x] 3.1 Ejecutar la suite completa y las comprobaciones de estilo del frontend: `pnpm test`, `pnpm lint` y `pnpm format:check` en `frontend/`; verificar que los tres quedan en verde.
- [x] 3.2 Prueba manual en navegador del flujo de raids (actualización SSE de conteos, confirmar/quitar asistencia con rollback, borrado por creador, paginación); pedir al usuario las credenciales de pruebas con las que debe autenticarse antes de ejecutarla.

## Workflow follow-up

- Archive el change cuando se satisfagan los requisitos de revisión del proyecto.
- Verificar el resultado archivado (`openspec validate`).
