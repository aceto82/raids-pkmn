import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import {
  MatAutocompleteModule,
  MatAutocompleteSelectedEvent,
} from '@angular/material/autocomplete';
import { MatOptionModule } from '@angular/material/core';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatIconModule } from '@angular/material/icon';
import { EMPTY, catchError, debounceTime, distinctUntilChanged, switchMap, tap } from 'rxjs';

import { Pokemon, PokemonSummary } from '../../models/pokemon';
import { PokemonsService } from '../../service/pokemons.service';

/**
 * Búsqueda de Pokémon por nombre (autocomplete) reutilizable.
 *
 * Filtra el catálogo del backend por nombre (con debounce) y, al seleccionar un
 * Pokémon, obtiene su detalle (con sprites) y lo emite mediante `selectedPokemon`.
 */
@Component({
  selector: 'app-pokemon-search',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatAutocompleteModule,
    MatOptionModule,
    MatProgressSpinnerModule,
    MatIconModule,
  ],
  template: `
    <mat-form-field appearance="outline">
      <mat-label>Jefe de incursión</mat-label>
      <input
        matInput
        [matAutocomplete]="autocomplete"
        id="pokemon-search"
        [formControl]="searchControl"
      />
      <mat-autocomplete
        #autocomplete
        [displayWith]="pokemonDisplayName"
        (optionSelected)="onOptionSelected($event)"
      >
        @for (p of pokemonOptions(); track p.id) {
          <mat-option [value]="p">{{ p.name }}</mat-option>
        }
      </mat-autocomplete>
    </mat-form-field>

    @if (search().trim() && loading()) {
      <div class="search-state">
        <mat-spinner diameter="24" class="spinner"></mat-spinner>
      </div>
    } @else if (search().trim() && error()) {
      <div class="search-state error">
        <mat-icon class="state-icon" aria-hidden="true">cloud_off</mat-icon>
        <p>No se pudo buscar el Pokémon.</p>
      </div>
    } @else if (search().trim() && pokemonOptions().length === 0) {
      <div class="search-state empty">
        <mat-icon class="state-icon" aria-hidden="true">search_off</mat-icon>
        <p>No hay resultados para «{{ search() }}».</p>
      </div>
    }
  `,
  styles: [
    `
      .search-state {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 8px;
        padding: 8px 0;
      }
      .search-state p {
        margin: 0;
      }
      .state-icon {
        font-size: 20px;
        width: 20px;
        height: 20px;
        opacity: 0.6;
      }
      .search-state.error .state-icon {
        color: var(--mat-sys-error);
        opacity: 0.9;
      }
      .search-state.error,
      .search-state.empty {
        color: var(--mat-sys-on-surface);
        opacity: 0.85;
        font-size: 0.9rem;
      }
      .spinner {
        color: var(--mat-sys-primary);
      }
    `,
  ],
})
export class PokemonSearchComponent {
  pokemonsService = inject(PokemonsService);

  /** Control del input de búsqueda. */
  searchControl = new FormControl('');

  /** Término de búsqueda (se mantiene en sync con el control). */
  search = signal('');

  /** Resultados de la búsqueda. */
  pokemonOptions = signal<PokemonSummary[]>([]);

  /** Estado de carga de la búsqueda. */
  loading = signal(false);

  /** Estado de error de la búsqueda. */
  error = signal(false);

  /** Emite el Pokémon seleccionado (con sprites) al seleccionar una opción. */
  selectedPokemon = output<Pokemon | null>();

  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    this.searchControl.valueChanges
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        // switchMap cancela la consulta anterior: solo la última cuenta y una respuesta
        // vieja nunca sobrescribe a la nueva.
        switchMap((query) => {
          // Al seleccionar una opción el control recibe el objeto completo; el término de
          // búsqueda siempre se mantiene como string para no romper el template ni la API.
          const term = typeof query === 'string' ? query : '';
          this.search.set(term);
          if (!term.trim()) {
            this.pokemonOptions.set([]);
            this.loading.set(false);
            this.error.set(false);
            return EMPTY;
          }
          this.loading.set(true);
          this.error.set(false);
          return this.pokemonsService.searchPokemons(term).pipe(
            tap((page) => {
              this.pokemonOptions.set(page.content);
              this.loading.set(false);
            }),
            catchError(() => {
              this.pokemonOptions.set([]);
              this.loading.set(false);
              this.error.set(true);
              return EMPTY;
            }),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe();
  }

  /** Muestra el nombre del Pokémon en el input cuando hay una opción seleccionada. */
  pokemonDisplayName = (pokemon: PokemonSummary | null): string => pokemon?.name ?? '';

  onOptionSelected(event: MatAutocompleteSelectedEvent): void {
    const summary = event.option.value as PokemonSummary;
    if (!summary) {
      return;
    }
    this.pokemonsService
      .getPokemon(summary.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (pokemon) => this.selectedPokemon.emit(pokemon),
        error: () => this.selectedPokemon.emit(null),
      });
  }
}
