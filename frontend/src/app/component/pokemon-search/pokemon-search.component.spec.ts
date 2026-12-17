import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { of } from 'rxjs';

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
  spriteUrl: 'https://example.com/pikachu.png',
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
      providers: [
        provideZonelessChangeDetection(),
        { provide: PokemonsService, useValue: { searchPokemons, getPokemon } },
      ],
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
});
