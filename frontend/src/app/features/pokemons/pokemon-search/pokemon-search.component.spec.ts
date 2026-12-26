import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';

import { PokemonSearchComponent } from './pokemon-search.component';
import type {
  Pokemon,
  PokemonPageResponse,
  PokemonSummary,
} from '@features/pokemons/models/pokemon';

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
  let httpMock: HttpTestingController;

  /** Espera a que el debounce (300 ms) del control propague el valor. */
  const afterDebounce = () => new Promise((resolve) => setTimeout(resolve, 350));

  /**
   * Deja que el recurso procese la respuesta ya resolvida por `flush` y refresca el
   * template: la entrega de la respuesta viaja en un microtask, no es síncrona.
   */
  const settle = async () => {
    await Promise.resolve();
    fixture.detectChanges();
  };

  /** Peticiones de búsqueda del catálogo que coinciden con el término dado. */
  const searchRequests = (term: string) =>
    httpMock.match(
      (request) =>
        request.url.includes('/api/v1/pokemons') && request.params.get('search') === term,
    );

  /** Petición de detalle del Pokémon con id dado. */
  const detailRequest = (id: number) =>
    httpMock.expectOne((request) => request.url.endsWith(`/api/v1/pokemons/${id}`));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PokemonSearchComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(PokemonSearchComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    // Las peticiones canceladas (race condition y limpieza al destruir) no se pueden
    // resolver: se ignoran al verificar que no quede ninguna abierta.
    httpMock.verify({ ignoreCancelled: true });
  });

  it('no rompe el change detection cuando el control recibe el objeto de la opción seleccionada', async () => {
    // Simula la selección de `<mat-option [value]="p">`: el control recibe el objeto completo.
    component.searchControl.setValue(PIKACHU_SUMMARY as unknown as string);
    await afterDebounce();

    expect(() => fixture.detectChanges()).not.toThrow();
    expect(component.search()).toBe('');
    // Sin término de búsqueda no se dispara ninguna petición (request condicional).
    expect(httpMock.match(() => true).length).toBe(0);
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

    searchRequests('pika')[0].flush(PAGE);
    await settle();

    expect(component.search()).toBe('pika');
    expect(component.pokemonOptions()).toEqual([PIKACHU_SUMMARY]);
    expect(component.loading()).toBeFalsy();

    const event = { option: { value: PIKACHU_SUMMARY } } as unknown as MatAutocompleteSelectedEvent;
    component.onOptionSelected(event);
    fixture.detectChanges();

    detailRequest(25).flush(PIKACHU);
    await settle();

    expect(emitted).toEqual([PIKACHU]);
  });

  it('muestra el estado vacío cuando la búsqueda no devuelve resultados', async () => {
    component.searchControl.setValue('zzz');
    await afterDebounce();
    fixture.detectChanges();

    searchRequests('zzz')[0].flush({ ...PAGE, content: [], totalElements: 0 });
    await settle();

    expect(component.pokemonOptions()).toEqual([]);
    expect(fixture.nativeElement.textContent).toContain('No hay resultados para «zzz».');
  });

  it('muestra el estado de error cuando la búsqueda falla', async () => {
    component.searchControl.setValue('pika');
    await afterDebounce();
    fixture.detectChanges();

    searchRequests('pika')[0].flush(null, { status: 500, statusText: 'Server Error' });
    await settle();

    expect(component.error()).toBeTruthy();
    expect(component.pokemonOptions()).toEqual([]);
    expect(fixture.nativeElement.textContent).toContain('No se pudo buscar el Pokémon.');
  });

  it('la consulta anterior se cancela al llegar una nueva y no sobrescribe a la más reciente', async () => {
    component.searchControl.setValue('pika');
    await afterDebounce();
    component.searchControl.setValue('mewtwo');
    await afterDebounce();
    fixture.detectChanges();

    // httpResource aborta la petición en vuelo cuando cambia la request: la respuesta
    // vieja no solo se ignora, ni siquiera llega a emitirse.
    const [cancelled] = searchRequests('pika');
    expect(cancelled.cancelled).toBeTruthy();

    httpMock.expectOne((request) => request.params.get('search') === 'mewtwo').flush(PAGE_MEWTWO);
    await settle();

    expect(component.pokemonOptions()).toEqual([MEWTWO_SUMMARY]);
    expect(component.loading()).toBe(false);
  });

  it('no actualiza el estado de la búsqueda tras destruir el componente', async () => {
    component.searchControl.setValue('pika');
    await afterDebounce();
    fixture.detectChanges();
    expect(component.loading()).toBe(true);

    fixture.destroy();

    // Al destruirse el componente se aborta la petición en vuelo: no hay respuesta que
    // pueda actualizar la lista ni los estados de carga o error.
    const [pending] = searchRequests('pika');
    expect(pending.cancelled).toBeTruthy();
    expect(component.pokemonOptions()).toEqual([]);
  });

  it('no emite el detalle del Pokémon seleccionado tras destruir el componente', async () => {
    const emitted: (Pokemon | null)[] = [];
    component.selectedPokemon.subscribe((pokemon) => emitted.push(pokemon));

    const event = { option: { value: PIKACHU_SUMMARY } } as unknown as MatAutocompleteSelectedEvent;
    component.onOptionSelected(event);
    fixture.detectChanges();

    fixture.destroy();

    expect(detailRequest(25).cancelled).toBeTruthy();
    expect(emitted).toEqual([]);
  });
});
