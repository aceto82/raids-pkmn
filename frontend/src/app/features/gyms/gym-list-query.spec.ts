import { DestroyRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';

import { createGymListQuery, GymListQuery, SEARCH_DEBOUNCE_MS } from './gym-list-query';

interface AdminQuery extends GymListQuery {
  status: string | undefined;
}

/** Espera a que pase el debounce del buscador. */
const waitDebounce = (): Promise<void> =>
  new Promise((resolve) => setTimeout(resolve, SEARCH_DEBOUNCE_MS + 50));

describe('createGymListQuery', () => {
  let destroyRef: DestroyRef;
  let helper: ReturnType<typeof createGymListQuery<AdminQuery>>;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    destroyRef = TestBed.inject(DestroyRef);
    helper = createGymListQuery<AdminQuery>(destroyRef, {
      status: undefined,
      search: '',
      city: '',
      page: 0,
    });
  });

  it('arranca con la consulta inicial y la página sincronizada', () => {
    expect(helper.query()).toEqual({ status: undefined, search: '', city: '', page: 0 });
    expect(helper.page()).toBe(0);
    expect(helper.search()).toBe('');
  });

  it('applyFilters reescribe la consulta y sincroniza la página', () => {
    helper.applyFilters({ status: 'PENDIENTE', page: 0 });

    expect(helper.query().status).toBe('PENDIENTE');
    expect(helper.page()).toBe(0);
  });

  it('applyFilters conserva los demás filtros activos', () => {
    helper.applyFilters({ city: 'Bucaramanga' });
    helper.applyFilters({ page: 2 });

    expect(helper.query().city).toBe('Bucaramanga');
    expect(helper.query().page).toBe(2);
  });

  it('onSearchInput aplica el término con debounce y resetea la página al aplicar', async () => {
    helper.applyFilters({ page: 3 });
    helper.onSearchInput('gym');

    // Antes del debounce la consulta aún no tiene el término.
    expect(helper.query().search).toBe('');
    await waitDebounce();

    expect(helper.query().search).toBe('gym');
    expect(helper.query().page).toBe(0);
    expect(helper.page()).toBe(0);
  });

  it('onSearchInput no repite el mismo término (distinctUntilChanged)', async () => {
    helper.onSearchInput('gym');
    await waitDebounce();
    helper.onSearchInput('gym');
    await waitDebounce();

    expect(helper.query().search).toBe('gym');
  });

  it('el término tecleado queda disponible en la señal search antes del debounce', () => {
    helper.onSearchInput('gym');

    expect(helper.search()).toBe('gym');
    expect(helper.query().search).toBe('');
  });
});
