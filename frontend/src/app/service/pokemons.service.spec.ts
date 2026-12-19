import { TestBed } from '@angular/core/testing';

import { environment } from '../../environments/environment';
import { PokemonsService } from './pokemons.service';

describe('PokemonsService', () => {
  let service: PokemonsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(PokemonsService);
  });

  it('searchPokemonsRequest describe el GET /api/v1/pokemons con paginación por defecto', () => {
    const descriptor = service.searchPokemonsRequest('pikachu');

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/pokemons`);
    // Este servicio pasa los params como objeto plano (httpResource los serializa).
    expect(descriptor.params).toEqual({ search: 'pikachu', page: 0, size: 20 });
  });

  it('searchPokemonsRequest respeta página y tamaño personalizados', () => {
    const descriptor = service.searchPokemonsRequest('mewtwo', 3, 50);

    expect(descriptor.params).toEqual({ search: 'mewtwo', page: 3, size: 50 });
  });

  it('getPokemonRequest describe el GET /api/v1/pokemons/{id}', () => {
    const descriptor = service.getPokemonRequest(25);

    expect(descriptor.url).toBe(`${environment.backendUrl}/api/v1/pokemons/25`);
    expect(descriptor.params).toBeUndefined();
  });
});
