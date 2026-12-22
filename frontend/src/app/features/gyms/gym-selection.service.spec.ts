import { TestBed } from '@angular/core/testing';

import { GymSelectionService } from './gym-selection.service';
import type { Gym } from '@features/gyms/models/gym';

describe('GymSelectionService', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Springfield',
    coordinates: { latitude: 1, longitude: 2 },
    status: 'ACTIVO',
  };

  let service: GymSelectionService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(GymSelectionService);
  });

  it('empieza sin gimnasio seleccionado', () => {
    expect(service.selectedGym()).toBeNull();
  });

  it('select marca el gimnasio seleccionado', () => {
    service.select(gym);

    expect(service.selectedGym()).toBe(gym);
  });

  it('clear limpia la selección', () => {
    service.select(gym);
    service.clear();

    expect(service.selectedGym()).toBeNull();
  });
});
