# Design

## Context

La motivación está en `proposal.md` (punto 9 del informe de revisión consolidado). Estado actual que moldea el enfoque:

- `RaidsComponent` (`frontend/src/app/component/raids/raids.component.ts`) posee una señal local `raids = signal<Raid[]>([])` alimentada por `httpResource<RaidPage>` (decisión D4 de `migrate-async-state-to-resource`) y mutada con `list.map`/`list.filter` sobre copias spread en tres sitios: eventos SSE (`onRealtimeEvent`), confirmación optimista (`toggleConfirm`) y borrado optimista (`deleteRaid`).
- `store/gyms-list.store.ts` establece el patrón SignalStore del proyecto (`providedIn: 'root'`, `withState` + `withMethods`), pero sin `withEntities`.
- `@ngrx/signals` ^22.0.1 está instalado. API de entidades verificada contra los tipos: `withEntities<Raid>()` expone `entities(): Signal<Raid[]>`; operaciones `setAllEntities(list)`, `upsertEntity(entity)`, `updateEntity({ id, changes })`, `removeEntity(id)`, `removeAllEntities()`. `Raid.id` es `string` (UUID), por lo que el `selectId` por defecto (`id`) es válido.
- Paginación en servidor (`PAGE_SIZE = 8`): `raid_created` recarga la página visible porque la raid nueva puede caer en cualquier página.

## Goals / Non-Goals

**Goals:**

- `RaidListStore` como dueño de la colección de raids, con operaciones de entidad estandarizadas en lugar de mutaciones manuales.
- Comportamiento observable idéntico: eventos SSE, optimista con rollback, resync del stream, refresco periódico y paginación.
- Store testeable de forma aislada (spec propio, siguiendo `gyms-list.store.spec.ts`).

**Non-Goals:**

- No mover el fetch al store: `httpResource` sigue en el componente (D4 de `migrate-async-state-to-resource`).
- No gestionar paginación (`page`/`totalPages`) en el store: es estado de vista ligado al recurso.
- No conservar estado entre navegaciones (a diferencia de `GymsListStore`): el store se resetea al montar.
- Sin cambios de backend, de API ni de UI.

## Decisions

### D1. `RaidListStore` con `withEntities<Raid>`, scope root

`signalStore({ providedIn: 'root' }, withEntities<Raid>(), withMethods(...))` en `frontend/src/app/store/raid-list.store.ts`, con métodos finos que encapsulan las operaciones de entidad:

- `setCollection(raids: Raid[])` → `setAllEntities` (reemplaza la colección conservando el orden del servidor).
- `applyAttendance(raidId, confirmedCount)` → `updateEntity({ id, changes: { confirmedCount } })`.
- `upsertRaid(raid)` → `upsertEntity` (respuesta completa de confirm/quitar confirmación).
- `removeRaid(raidId)` → `removeEntity`.
- `reset()` → `removeAllEntities`.

*Alternativa considerada:* `withState<Raid[]>` + métodos (patrón de `GymsListStore`). Descartada: el objetivo del change son precisamente las operaciones estandarizadas por id y separar la lógica de mutación del componente.

### D2. El fetch sigue en el componente con `httpResource`

El recurso continúa siendo la fuente del fetch; al resolver, el componente llama `store.setCollection(page.content)` (sustituye al `effect` que hoy hace `raids.set(paginated.content)`). Preserva D4 de `migrate-async-state-to-resource`: el valor del recurso es de solo lectura y la colección es la fuente de verdad del render.

*Alternativa considerada:* mover el fetch al store (`rxMethod`/resource del store). Descartada: amplía alcance y contradice una decisión ya documentada y testeada.

### D3. Reset del store al inicializar el componente

Al ser root, el estado sobrevive entre navegaciones. `RaidsComponent.ngOnInit` llama `store.reset()` para que al remontar la pantalla se muestre el estado de carga/lista vacía como hoy (hoy cada instancia nace con `signal([])`).

*Alternativa considerada:* store con instancia por componente. Descartada: inconsistente con el patrón del proyecto (`GymsListStore` es root) y añade complejidad de DI sin beneficio.

### D4. Confirmación optimista: snapshot → `updateEntity` → `upsertEntity`/rollback por entidad

Antes de mutar se captura la entidad actual; el cambio optimista usa `updateEntity({ id, changes: { confirmedByMe, confirmedCount } })`; al resolver bien, `upsertRaid(updated)` con la raid completa del servidor; al fallar, `upsertRaid(previous)` restaura solo esa entidad, sin afectar al resto de la lista. Equivalente al rollback por `map` de hoy. El guard `pendingToggles` (dobles toggles) permanece en el componente: es estado de interacción de UI.

### D5. Borrado optimista: snapshot de la lista completa → `removeEntity` → `setAllEntities(previous)` al fallar

Restaurar solo la entidad borrada con `upsertEntity` la añadiría al final de `ids` (perdería su posición original). Para conservar el comportamiento exacto actual (restaurar la lista con su orden), se captura `entities()` antes de borrar y, si el servidor falla, se restaura entera con `setAllEntities(previous)`.

*Alternativa considerada:* restauración de entidad única. Descartada: cambia el orden visible en la ruta de error.

### D6. `raid_created` mantiene `reload()`

Con paginación en servidor la raid nueva puede caer en cualquier página: se recarga la página visible en vez de insertar a mano. Sin cambios.

### D7. `loading`/`error` siguen computados en el componente

`loading = listResource.isLoading() && store.entities().length === 0`; el store no conoce el recurso. Las tripletas de estado asíncrono no se replican en el store (coherente con D2).

## Risks / Trade-offs

- **[Estado root persiste entre navegaciones]** → Reset en `ngOnInit` (D3); escenario "remontar muestra carga" cubierto por test del componente.
- **[El beneficio O(1) de `withEntities` es limitado: la colección solo contiene la página actual (8 ítems)]** → Asumido conscientemente: el valor del change son las operaciones estandarizadas y la lógica de mutación testeable, no el rendimiento de lookup (matiz documentado en la revisión del punto 9).
- **[Carrera entre evento SSE y update optimista en vuelo]** → Mismo comportamiento que hoy (gana la última escritura; la resolución del recurso reemplaza la colección). Sin regresión.
- **[Adaptar tests del componente]** → Los escenarios de `raids.component.spec.ts` (SSE, optimista, rollback) se conservan apuntando al store; el store gana spec propio.

## Migration Plan

Refactor interno: sin pasos de despliegue ni datos que migrar. Rollback = revert del commit. Verificación previa al commit (según `AGENTS.md`): `pnpm test`, `pnpm lint` y `pnpm format` en `frontend/`.
