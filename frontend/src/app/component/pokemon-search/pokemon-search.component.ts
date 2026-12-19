import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { httpResource } from '@angular/common/http';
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
import { debounceTime, distinctUntilChanged } from 'rxjs';

import type { Pokemon, PokemonPageResponse, PokemonSummary } from '../../models/pokemon';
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
  private readonly pokemonsService = inject(PokemonsService);

  /** Control del input de búsqueda. */
  searchControl = new FormControl('');

  /** Término de búsqueda (se mantiene en sync con el control). */
  search = signal('');

  /** Emite el Pokémon seleccionado (con sprites) al seleccionar una opción. */
  selectedPokemon = output<Pokemon | null>();

  private readonly destroyRef = inject(DestroyRef);

  /**
   * Término debounced que alimenta la búsqueda: el recurso solo se dispara cuando
   * cambia, y `httpResource` cancela la petición anterior si llega una nueva
   * (garantía de race condition, change fix-pokemon-search-race).
   */
  private readonly term = signal('');

  /** ID del Pokémon del que se pide el detalle; `null` significa que no hay ninguno pendiente. */
  private readonly detailId = signal<number | null>(null);

  /** Búsqueda del catálogo; petición condicional: sin término no se consulta el servidor. */
  private readonly searchResource = httpResource<PokemonPageResponse>(() => {
    const term = this.term().trim();
    return term ? this.pokemonsService.searchPokemonsRequest(term) : undefined;
  });

  /** Detalle del Pokémon seleccionado. */
  private readonly detailResource = httpResource<Pokemon>(() => {
    const id = this.detailId();
    return id === null ? undefined : this.pokemonsService.getPokemonRequest(id);
  });

  /** Resultados de la búsqueda. */
  readonly pokemonOptions = computed<PokemonSummary[]>(() =>
    this.searchResource.hasValue() ? this.searchResource.value().content : [],
  );

  /** Estado de carga de la búsqueda. */
  readonly loading = computed(() => this.searchResource.isLoading());

  /** Estado de error de la búsqueda. */
  readonly error = computed(() => this.searchResource.status() === 'error');

  constructor() {
    this.searchControl.valueChanges
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        // takeUntilDestroyed cancela la suscripción al destruir el componente: ningún
        // efecto sobrevive a la navegación (cambio migrate-async-state-to-resource).
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((query) => {
        // Al seleccionar una opción el control recibe el objeto completo; el término de
        // búsqueda siempre se mantiene como string para no romper el template ni la API.
        const value = typeof query === 'string' ? query : '';
        this.search.set(value);
        this.term.set(value);
      });

    // El detalle se emite cuando el recurso lo resuelve; si falla se emite `null`,
    // el mismo contrato que tenía la suscripción manual anterior.
    effect(() => {
      if (this.detailId() === null) {
        return;
      }
      if (this.detailResource.hasValue()) {
        this.selectedPokemon.emit(this.detailResource.value() as Pokemon);
      } else if (this.detailResource.status() === 'error') {
        this.selectedPokemon.emit(null);
      }
    });
  }

  /** Muestra el nombre del Pokémon en el input cuando hay una opción seleccionada. */
  pokemonDisplayName = (pokemon: PokemonSummary | null): string => pokemon?.name ?? '';

  onOptionSelected(event: MatAutocompleteSelectedEvent): void {
    const summary = event.option.value as PokemonSummary;
    if (!summary) {
      return;
    }
    this.detailId.set(summary.id);
    // Si se vuelve a seleccionar el mismo Pokémon la petición no cambia y el recurso
    // no se re-dispara: se fuerza la recarga para emitir de nuevo el detalle.
    this.detailResource.reload();
  }
}
