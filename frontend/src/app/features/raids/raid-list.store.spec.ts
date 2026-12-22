import { TestBed } from '@angular/core/testing';

import type { Gym } from '@features/gyms/models/gym';
import type { Raid } from '@features/raids/models/raid';
import { RaidListStore } from './raid-list.store';

/** Factoria de raids de prueba con valores por defecto y sobrescrituras. */
const makeRaid = (overrides: Partial<Raid> = {}): Raid => ({
  id: 'raid-1',
  gym: {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
    status: 'ACTIVO',
  } satisfies Gym,
  bossId: 150,
  bossName: 'Mewtwo',
  bossTypes: ['psychic'],
  bossShiny: false,
  bossDark: true,
  sprites: null,
  level: null,
  gymColor: 'yellow',
  weatherBoosted: false,
  round: 1,
  raidTime: '2026-06-27T15:30:00-05:00',
  confirmedCount: 2,
  confirmedByMe: false,
  canDelete: false,
  createdBy: 'ana',
  ...overrides,
});

describe('RaidListStore', () => {
  let store: InstanceType<typeof RaidListStore>;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    store = TestBed.inject(RaidListStore);
  });

  it('arranca con la colección vacía', () => {
    expect(store.entities()).toEqual([]);
  });

  it('setCollection reemplaza la colección conservando el orden del servidor', () => {
    const first = makeRaid({ id: 'raid-1' });
    const second = makeRaid({ id: 'raid-2', bossName: 'Rayquaza' });

    store.setCollection([first, second]);

    expect(store.entities()).toEqual([first, second]);
  });

  it('setCollection elimina las entidades que ya no están en la colección', () => {
    store.setCollection([makeRaid({ id: 'raid-1' }), makeRaid({ id: 'raid-2' })]);

    store.setCollection([makeRaid({ id: 'raid-2' })]);

    expect(store.entities().map((raid) => raid.id)).toEqual(['raid-2']);
  });

  it('applyAttendance actualiza solo el conteo de confirmados', () => {
    store.setCollection([makeRaid({ id: 'raid-1', confirmedCount: 2 })]);

    store.applyAttendance('raid-1', 9);

    expect(store.entities()[0].confirmedCount).toBe(9);
    expect(store.entities()[0].confirmedByMe).toBeFalse();
  });

  it('updateConfirmation actualiza confirmedByMe y el conteo', () => {
    store.setCollection([makeRaid({ id: 'raid-1', confirmedCount: 2 })]);

    store.updateConfirmation('raid-1', true, 3);

    expect(store.entities()[0]).toEqual(
      jasmine.objectContaining({ confirmedByMe: true, confirmedCount: 3 }),
    );
  });

  it('upsertRaid inserta una raid nueva al final', () => {
    store.setCollection([makeRaid({ id: 'raid-1' })]);

    store.upsertRaid(makeRaid({ id: 'raid-2' }));

    expect(store.entities().map((raid) => raid.id)).toEqual(['raid-1', 'raid-2']);
  });

  it('upsertRaid reemplaza una raid existente conservando su posición', () => {
    store.setCollection([
      makeRaid({ id: 'raid-1', confirmedCount: 2 }),
      makeRaid({ id: 'raid-2' }),
    ]);

    store.upsertRaid(makeRaid({ id: 'raid-1', confirmedCount: 5, confirmedByMe: true }));

    expect(store.entities().map((raid) => raid.id)).toEqual(['raid-1', 'raid-2']);
    expect(store.entities()[0]).toEqual(
      jasmine.objectContaining({ confirmedCount: 5, confirmedByMe: true }),
    );
  });

  it('removeRaid elimina la raid por id', () => {
    store.setCollection([makeRaid({ id: 'raid-1' }), makeRaid({ id: 'raid-2' })]);

    store.removeRaid('raid-1');

    expect(store.entities().map((raid) => raid.id)).toEqual(['raid-2']);
  });

  it('reset vacía la colección', () => {
    store.setCollection([makeRaid()]);

    store.reset();

    expect(store.entities()).toEqual([]);
  });
});
