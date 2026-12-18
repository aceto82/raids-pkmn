import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { ReplaySubject, of } from 'rxjs';

import { PokemonSearchComponent } from './pokemon-search.component';
import { PokemonsService } from '../../service/pokemons.service';
import { Pokemon, PokemonPageResponse, PokemonSummary } from '../../models/pokemon';

const PIKACHU_SUMMARY: PokemonSummary = {
  id: 25,
  name: 'Pikachu',
  types: ['electric'],
  spriteUrl: 'https://example.com/pikachu.png',
};

const PIKACHU: Pokemon = {
  id: 25,
  name: 'Pikachu',
  types: ['electric'],
  sprites: {
    front_default: 'https://example.com/pikachu.png',
    front_shiny: 'https://example.com/pikachu-shiny.png',
  },
};

const PAGE: PokemonPageResponse = {
  content: [PIKACHU_SUMMARY],
  totalPages: 1,
  totalElements: 1,
  pageNumber: 0,
  pageSize: 20,
};

const MEWTWO_SUMMARY: PokemonSummary = {
  id: 150,
  name: 'Mewtwo',
  types: ['psychic'],
  spriteUrl: 'https://example.com/mewtwo.png',
};

const PAGE_MEWTWO: PokemonPageResponse = {
  content: [MEWTWO_SUMMARY],
  totalPages: 1,
  totalElements: 1,
  pageNumber: 0,
  pageSize: 20,
};

describe('PokemonSearchComponent', () => {
  let fixture: ComponentFixture<PokemonSearchComponent>;
  let component: PokemonSearchComponent;
  let searchPokemons: jasmine.Spy;
  let getPokemon: jasmine.Spy;

  /** Espera a que el debounce (300 ms) del control propague el valor. */
  const afterDebounce = () => new Promise((resolve) => setTimeout(resolve, 350));

  beforeEach(async () => {
    searchPokemons = jasmine.createSpy('searchPokemons').and.returnValue(of(PAGE));
    getPokemon = jasmine.createSpy('getPokemon').and.returnValue(of(PIKACHU));

    await TestBed.configureTestingModule({
      imports: [PokemonSearchComponent],
      providers: [{ provide: PokemonsService, useValue: { searchPokemons, getPokemon } }],
    }).compileComponents();

    fixture = TestBed.createComponent(PokemonSearchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('no rompe el change detection cuando el control recibe el objeto de la opción seleccionada', async () => {
    // Simula la selección de `<mat-option [value]="p">`: el control recibe el objeto completo.
    component.searchControl.setValue(PIKACHU_SUMMARY as unknown as string);
    await afterDebounce();

    expect(() => fixture.detectChanges()).not.toThrow();
    expect(component.search()).toBe('');
    expect(searchPokemons).not.toHaveBeenCalled();
  });

  it('muestra el nombre del Pokémon en el input tras seleccionar una opción', async () => {
    component.searchControl.setValue(PIKACHU_SUMMARY as unknown as string);
    await afterDebounce();
    // El trigger de autocomplete escribe el valor de display en el input de forma asíncrona.
    await Promise.resolve();
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('input') as HTMLInputElement;
    expect(input.value).toBe('Pikachu');
  });

  it('busca por texto y emite el detalle del Pokémon seleccionado', async () => {
    const emitted: (Pokemon | null)[] = [];
    component.selectedPokemon.subscribe((pokemon) => emitted.push(pokemon));

    component.searchControl.setValue('pika');
    await afterDebounce();
    fixture.detectChanges();

    expect(searchPokemons).toHaveBeenCalledWith('pika');
    expect(component.search()).toBe('pika');
    expect(component.pokemonOptions()).toEqual([PIKACHU_SUMMARY]);

    const event = { option: { value: PIKACHU_SUMMARY } } as unknown as MatAutocompleteSelectedEvent;
    component.onOptionSelected(event);
    expect(getPokemon).toHaveBeenCalledWith(25);
    expect(emitted).toEqual([PIKACHU]);
  });

  it('la respuesta de una consulta anterior no sobrescribe a la más reciente', async () => {
    const pikaPage = new ReplaySubject<PokemonPageResponse>(1);
    const mewtwoPage = new ReplaySubject<PokemonPageResponse>(1);
    searchPokemons.and.returnValues(pikaPage.asObservable(), mewtwoPage.asObservable());

    component.searchControl.setValue('pika');
    await afterDebounce();
    component.searchControl.setValue('mewtwo');
    await afterDebounce();

    // La respuesta de la consulta vieja llega después que la de la nueva: switchMap
    // ya la canceló, así que no debe sobrescribir los resultados de 'mewtwo'.
    pikaPage.next(PAGE);
    mewtwoPage.next(PAGE_MEWTWO);

    expect(searchPokemons).toHaveBeenCalledWith('pika');
    expect(searchPokemons).toHaveBeenCalledWith('mewtwo');
    expect(component.pokemonOptions()).toEqual([MEWTWO_SUMMARY]);
    expect(component.loading()).toBe(false);
  });

  it('no actualiza el estado de la búsqueda tras destruir el componente', async () => {
    const pending = new ReplaySubject<PokemonPageResponse>(1);
    searchPokemons.and.returnValue(pending.asObservable());

    component.searchControl.setValue('pika');
    await afterDebounce();
    expect(component.loading()).toBe(true);

    fixture.destroy();
    pending.next(PAGE);

    // La suscripción fue cancelada al destruir: ni resultados ni estado de carga cambian.
    expect(component.pokemonOptions()).toEqual([]);
    expect(component.loading()).toBe(true);
  });

  it('no emite el detalle del Pokémon seleccionado tras destruir el componente', async () => {
    const pendingDetail = new ReplaySubject<Pokemon>(1);
    getPokemon.and.returnValue(pendingDetail.asObservable());
    const emitted: (Pokemon | null)[] = [];
    component.selectedPokemon.subscribe((pokemon) => emitted.push(pokemon));

    const event = { option: { value: PIKACHU_SUMMARY } } as unknown as MatAutocompleteSelectedEvent;
    component.onOptionSelected(event);
    fixture.destroy();
    pendingDetail.next(PIKACHU);

    expect(emitted).toEqual([]);
  });
});
