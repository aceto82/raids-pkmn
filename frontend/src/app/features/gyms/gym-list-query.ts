import { computed, DestroyRef, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';

/** Milisegundos de debounce del término de búsqueda (mismo patrón en los listados). */
export const SEARCH_DEBOUNCE_MS = 300;

/** Consulta de un listado paginado: filtros aplicados y página a pedir. */
export interface GymListQuery {
  /** Término de búsqueda ya aplicado (con debounce). */
  search: string;
  /** Ciudad seleccionada; cadena vacía = sin filtro de ciudad. */
  city: string;
  /** Página actual del paginador (0-indexed). */
  page: number;
}

/**
 * Andamiaje de consulta de los listados de gimnasios (change
 * my-gyms-filters-and-pagination): señal de consulta, debounce del término de
 * búsqueda ligado al ciclo de vida del componente y reescritura de la consulta
 * con reseteo de página. Lo comparten `AdminGymsComponent` y `MyGymsComponent`;
 * `GymsComponent` no lo usa (su store de restore y el filtro de cercanía lo
 * hacen estructuralmente distinto).
 *
 * El tipo de consulta es genérico: el llamador declara qué filtros tiene (admin
 * añade `status`) y el helper solo gestiona búsqueda, ciudad y página.
 */
export function createGymListQuery<TQuery extends GymListQuery>(
  destroyRef: DestroyRef,
  initialQuery: TQuery,
): {
  /** Señal con la consulta aplicada; dispara el fetch del listado. */
  readonly query: () => TQuery;
  /** Señal con el término tecleado, aún sin aplicar (se aplica con debounce). */
  readonly search: () => string;
  /** Señal con la página actual; alimenta el paginador. */
  readonly page: () => number;
  /** Escribe un término de búsqueda: resetea la página de inmediato; el debounce aplica la petición. */
  onSearchInput(term: string): void;
  /** Reescribe la consulta con los valores dados, sobre la consulta activa. */
  applyFilters(change: Partial<TQuery>): void;
} {
  const query = signal<TQuery>(initialQuery);
  const search = signal('');
  const page = signal(initialQuery.page);
  const searchTerms = new Subject<string>();

  // Debounce del término de búsqueda sin `setTimeout` manual: la suscripción
  // muere con el componente, así que una búsqueda pendiente no dispara
  // peticiones huérfanas.
  searchTerms
    .pipe(debounceTime(SEARCH_DEBOUNCE_MS), distinctUntilChanged(), takeUntilDestroyed(destroyRef))
    .subscribe((term) => applyFilters({ search: term, page: 0 } as Partial<TQuery>));

  /**
   * Reescribe la consulta con los valores dados, sobre la activa. Cualquier
   * cambio de filtro llega siempre con `page: 0` desde sus llamadores, de modo
   * que la paginación nunca queda fuera del rango del nuevo resultado.
   */
  function applyFilters(change: Partial<TQuery>): void {
    const next = { ...query(), ...change };
    query.set(next);
    // La señal `page` alimenta el paginador: se sincroniza con la consulta para
    // que el reset a página 0 de los filtros se refleje también en el componente.
    page.set(next.page);
  }

  return {
    query: computed(() => query()),
    search: computed(() => search()),
    page: computed(() => page()),
    onSearchInput(term: string): void {
      search.set(term);
      // Resetea a la página 0 de inmediato para que el paginador refleje el
      // estado del filtro, pero la petición se aplica con debounce.
      applyFilters({ page: 0 } as Partial<TQuery>);
      searchTerms.next(term);
    },
    applyFilters,
  };
}
