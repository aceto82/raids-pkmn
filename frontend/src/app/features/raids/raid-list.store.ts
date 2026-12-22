import { patchState, signalStore, withMethods } from '@ngrx/signals';
import {
  removeAllEntities,
  removeEntity,
  setAllEntities,
  updateEntity,
  upsertEntity,
  withEntities,
} from '@ngrx/signals/entities';

import type { Raid } from '@features/raids/models/raid';

/**
 * Colección de raids de la pantalla `/raids` (change introduce-raid-list-store,
 * punto 9 del informe de revisión consolidado). El fetch lo aporta `httpResource`
 * del componente (decisión D2 de migrate-async-state-to-resource) y el store posee
 * la colección: los eventos SSE y las actualizaciones optimistas se aplican como
 * operaciones de entidad estandarizadas en lugar de mutaciones manuales.
 */
export const RaidListStore = signalStore(
  { providedIn: 'root' },
  withEntities<Raid>(),
  withMethods((store) => ({
    /**
     * Reemplaza la colección conservando el orden del servidor: se usa al
     * resolver el recurso del listado (página visible, resync o refresco) y
     * para restaurar la lista completa si el borrado optimista falla (D5).
     */
    setCollection(raids: Raid[]): void {
      patchState(store, setAllEntities(raids));
    },

    /**
     * Actualización optimista de la confirmación del usuario actual (design D4):
     * cambia `confirmedByMe` y el conteo antes de la respuesta del servidor.
     */
    updateConfirmation(raidId: string, confirmedByMe: boolean, confirmedCount: number): void {
      patchState(store, updateEntity({ id: raidId, changes: { confirmedByMe, confirmedCount } }));
    },

    /** Aplica el conteo de confirmados de un evento SSE `raid_attendance_changed`. */
    applyAttendance(raidId: string, confirmedCount: number): void {
      patchState(store, updateEntity({ id: raidId, changes: { confirmedCount } }));
    },

    /**
     * Inserta o reemplaza una raid completa: respuesta del servidor al
     * confirmar/quitar confirmación y rollback de la actualización optimista.
     */
    upsertRaid(raid: Raid): void {
      patchState(store, upsertEntity(raid));
    },

    /** Elimina una raid por id (evento SSE `raid_deleted` y borrado optimista). */
    removeRaid(raidId: string): void {
      patchState(store, removeEntity(raidId));
    },

    /**
     * Vacía la colección: el componente la invoca al inicializarse para que al
     * remontar la pantalla se muestre el estado de carga (design D3).
     */
    reset(): void {
      patchState(store, removeAllEntities());
    },
  })),
);
