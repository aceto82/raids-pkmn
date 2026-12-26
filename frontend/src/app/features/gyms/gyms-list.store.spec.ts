import { TestBed } from '@angular/core/testing';

import type { Gym } from '@features/gyms/models/gym';
import { GymsListStore } from './gyms-list.store';

describe('GymsListStore', () => {
  let store: InstanceType<typeof GymsListStore>;

  const gym: Gym = {
    id: 'c6a9f5fa-86cd-56b4-948b-0daa8e106eee',
    name: 'Gimnasio Central',
    address: 'Calle Mayor 10',
    city: 'Barranca Bermeja',
    coordinates: { latitude: 40.4153, longitude: -3.6845 },
    status: 'ACTIVO',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({});
    store = TestBed.inject(GymsListStore);
  });

  it('arranca con el estado inicial vacío y sin cache', () => {
    expect(store.search()).toBe('');
    expect(store.page()).toBe(0);
    expect(store.gyms()).toEqual([]);
    expect(store.totalPages()).toBe(0);
    expect(store.scrollY()).toBe(0);
    expect(store.hasCache()).toBeFalsy();
  });

  it('setSearch guarda el término y resetea la página a 0', () => {
    store.setPage(3);
    store.setSearch('parque');
    expect(store.search()).toBe('parque');
    expect(store.page()).toBe(0);
  });

  it('setCity guarda la ciudad y resetea la página a 0', () => {
    store.setPage(3);
    store.setCity('Barrancabermeja');
    expect(store.city()).toBe('Barrancabermeja');
    expect(store.page()).toBe(0);
  });

  it('setPage guarda la página actual', () => {
    store.setPage(2);
    expect(store.page()).toBe(2);
  });

  it('setResults reemplaza la lista y marca la cache como disponible', () => {
    store.setResults([gym], 1, 5);
    expect(store.gyms()).toEqual([gym]);
    expect(store.page()).toBe(1);
    expect(store.totalPages()).toBe(5);
    expect(store.hasCache()).toBeTruthy();
  });

  it('setScroll guarda la posición de scroll', () => {
    store.setScroll(480);
    expect(store.scrollY()).toBe(480);
  });
});
