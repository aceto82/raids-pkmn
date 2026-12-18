# Proposal

## Why

El punto 9 del informe de revisión consolidado (2026-12-16) señala que `@ngrx/signals` está subutilizado: la lista de raids de la pantalla `/raids` vive como señal local del componente y se muta con lógica manual de `map`/`filter` sobre copias spread para aplicar eventos SSE y actualizaciones optimistas. El change archivado `migrate-async-state-to-resource` (2026-12-18) dejó explícitamente aplazada la alternativa de un store `withEntities` para raids («Alternativa B: store `withEntities` para raids — aplazado al punto 9 (change aparte)»). Este change lo cierra.

## What Changes

- Introducir `RaidListStore` (`signalStore` con `withEntities<Raid>`, clave `id`) como dueño de la colección de raids de la pantalla `/raids`, siguiendo el patrón ya establecido en `store/gyms-list.store.ts`.
- Reemplazar en `RaidsComponent` las mutaciones manuales (`raids.update(list => list.map(...))` / `list.filter(...)`) por operaciones de entidad estandarizadas: `upsertEntity`/`upsertEntities` para respuestas del servidor y eventos `raid_attendance_changed`, `updateEntity` para los cambios parciales optimistas de confirmación y `removeEntity` para `raid_deleted` y el borrado optimista.
- El fetch del listado sigue en el componente con `httpResource` (decisión D4 de `migrate-async-state-to-resource`): el recurso aporta el fetch y el store posee la colección; al resolver el recurso se reemplaza la colección con `setAllEntities`/`removeAllEntities` + `upsertEntities` preservando el orden del servidor.
- Conservar intactos los comportamientos existentes: actualización optimista de confirmación con rollback ante error, borrado optimista con restauración de la lista ante error, `raid_created` recargando la página visible (paginación en servidor), resync del stream y refresco periódico.
- Refactor interno sin cambios de comportamiento observable: no se modifica la API del backend ni la UI.

## Capabilities

### New Capabilities

(Ninguna.)

### Modified Capabilities

(Ninguna. El cambio es un refactor interno: los comportamientos ya están cubiertos por la capability `frontend` —«Pantalla de raids convocadas», «Confirmar y quitar asistencia desde la tarjeta», «Notificaciones de raids nuevas en tiempo real», «Resincronización del stream de eventos» y «Eliminación de la raid por su creador»— y ninguno de esos requerimientos cambia. Se marca `skip_specs: true` en `.openspec.yaml`, siguiendo el precedente de los changes `polish-frontend-signals-and-httpresource` y `extract-frontend-subcomponents`.)

## Impact

- **Código nuevo**: `frontend/src/app/store/raid-list.store.ts` y su spec de test (`raid-list.store.spec.ts`), siguiendo la convención de `gyms-list.store.ts`.
- **Código modificado**: `frontend/src/app/component/raids/raids.component.ts` (se retira la señal local `raids` y la lógica manual de upsert; se lee la colección del store) y `frontend/src/app/component/raids/raids.component.spec.ts` (los escenarios SSE/optimistas se adaptan al store).
- **Dependencias**: ninguna nueva — `@ngrx/signals` ^22.0.1 ya está en uso.
- **API/backend**: sin impacto.
