import { Mock } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot } from '@angular/router';

import { gymSelectedGuard } from './gym-selected.guard';
import { GymSelectionService } from '@features/gyms/gym-selection.service';
import type { Gym } from '@features/gyms/models/gym';

describe('gymSelectedGuard', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Springfield',
    coordinates: { latitude: 1, longitude: 2 },
    status: 'ACTIVO',
  };

  // El guard ignora los argumentos (CanActivateFn); se pasan mocks vacíos solo
  // para satisfacer la firma al invocarlo dentro del injection context.
  const route = {} as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;

  let gymSelection: GymSelectionService;
  let navigate: Mock;

  /** Ejecuta el guard en el injection context del TestBed. */
  const runGuard = (): ReturnType<typeof gymSelectedGuard> =>
    TestBed.runInInjectionContext(() => gymSelectedGuard(route, state));

  beforeEach(() => {
    navigate = vi.fn();
    TestBed.configureTestingModule({
      providers: [{ provide: Router, useValue: { navigate } }],
    });
    gymSelection = TestBed.inject(GymSelectionService);
  });

  it('redirige al inicio cuando no hay gimnasio seleccionado', () => {
    runGuard();

    expect(navigate).toHaveBeenCalledWith(['/']);
  });

  it('permite el acceso cuando hay un gimnasio seleccionado', () => {
    gymSelection.select(gym);

    expect(runGuard()).toBeTruthy();
    expect(navigate).not.toHaveBeenCalled();
  });
});
