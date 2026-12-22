import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';

import type { Gym } from '@features/gyms/models/gym';

/**
 * Estado de la última vista del listado de gimnasios (change restore-gyms-list-state).
 *
 * Se conserva en memoria durante la sesión para restaurar filtro, paginación,
 * lista de la página y posición de scroll al volver desde el formulario de la raid,
 * sin re-disparar la petición de listado.
 */
export interface GymsListState {
  /** Término de búsqueda activo en el listado. */
  search: string;
  /** Ciudad activa en el listado; cadena vacía = sin filtro. */
  city: string;
  /** Página actual del paginador (0-indexed). */
  page: number;
  /** Gimnasios de la página actual. */
  gyms: Gym[];
  /** Total de páginas devuelto por el servidor. */
  totalPages: number;
  /** Posición de scroll guardada al salir del listado. */
  scrollY: number;
  /** Indica si hay una vista anterior que restaurar. */
  hasCache: boolean;
}

const initialState: GymsListState = {
  search: '',
  city: '',
  page: 0,
  gyms: [],
  totalPages: 0,
  scrollY: 0,
  hasCache: false,
};

export const GymsListStore = signalStore(
  { providedIn: 'root' },
  withState<GymsListState>(initialState),
  withMethods((store) => ({
    /**
     * Guarda el término de búsqueda y resetea la paginación a la página 0
     * (requisito "Búsqueda reinicia la paginación").
     */
    setSearch(search: string): void {
      patchState(store, { search, page: 0 });
    },

    /**
     * Guarda la ciudad activa y resetea la paginación a la página 0
     * (requisito "Cambio de ciudad reinicia la paginación").
     */
    setCity(city: string): void {
      patchState(store, { city, page: 0 });
    },

    /**
     * Guarda la página a la que navegación futura debe restaurarse.
     */
    setPage(page: number): void {
      patchState(store, { page });
    },

    /**
     * Reemplaza el estado conservado con una respuesta fresca del servidor
     * (búsqueda o cambio de página). Marca la cache como disponible.
     */
    setResults(gyms: Gym[], page: number, totalPages: number): void {
      patchState(store, { gyms, page, totalPages, hasCache: true });
    },

    /**
     * Guarda la posición de scroll al salir del listado.
     */
    setScroll(scrollY: number): void {
      patchState(store, { scrollY });
    },
  })),
);
