import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpResourceRequest, httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';
import { firstValueFrom } from 'rxjs';

import type { Gym, GymPageResponse, GymStatus } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { PAGE_SIZE } from '@core/http/list-params';
import { deriveCities } from '@core/http/cities-resource';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';
import { PagerComponent } from '@shared/ui/pager/pager.component';

/**
 * Consulta del listado admin que dispara el fetch: los tres filtros (con el
 * término de búsqueda ya aplicado con debounce) y la página a pedir.
 *
 * Separada de las señales de los controles para que el debounce del buscador no
 * retrase el reset de paginación que hace `onSearchInput`.
 */
interface AdminGymsQuery {
  status: GymStatus | undefined;
  city: string;
  search: string;
  page: number;
}

/** Milisegundos de debounce del término de búsqueda (mismo patrón que el listado público). */
const SEARCH_DEBOUNCE_MS = 300;

/**
 * Panel de administración de gimnasios (rol `admin`): lista paginada y
 * filtrable por estado, ciudad y búsqueda sobre nombre o dirección, con
 * cambio de estado y edición reutilizando el formulario de creación
 * prellenado vía `?edit=<id>` (change gym-moderation-frontend; filtros y
 * paginador del change admin-gyms-filters-and-pagination).
 */
@Component({
  selector: 'app-admin-gyms',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    ListStateComponent,
    PagerComponent,
  ],
  templateUrl: './admin-gyms.component.html',
  styleUrl: './admin-gyms.component.scss',
})
export class AdminGymsComponent {
  private readonly gymsService = inject(GymsService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  /** Estado de moderación seleccionado; `undefined` = todos los estados. */
  readonly statusFilter = signal<GymStatus | undefined>(undefined);
  /** Ciudad seleccionada; cadena vacía = sin filtro de ciudad. */
  readonly cityFilter = signal('');
  /** Término de búsqueda tecleado, aún sin aplicar (se aplica con debounce). */
  readonly search = signal('');
  /** Página actual del paginador (0-indexed). */
  readonly page = signal(0);

  /** Términos de búsqueda tecleados, antes de aplicar el debounce. */
  private readonly searchTerms = new Subject<string>();

  /**
   * Consulta que dispara el fetch. Se mantiene en una señal propia para que el
   * debounce del buscador no retrase el reset de paginación de los demás filtros.
   */
  private readonly query = signal<AdminGymsQuery>({
    status: undefined,
    city: '',
    search: '',
    page: 0,
  });

  /**
   * Petición del listado. Se construye en un `computed` para que su referencia
   * solo cambie cuando cambian los filtros o la página: `httpResource` compara la
   * petición por identidad, así que un `reload()` no re-dispara un fetch nuevo.
   */
  private readonly listRequest = computed<HttpResourceRequest>(() => {
    const query = this.query();
    return this.gymsService.adminGymsRequest(query.page, PAGE_SIZE, {
      status: query.status,
      city: query.city || undefined,
      search: query.search.trim() || undefined,
    });
  });

  /** Listado paginado; se cancela solo al destruir el componente. */
  private readonly listResource = httpResource<GymPageResponse>(() => this.listRequest());

  /** Ciudades del catálogo admin (todos los estados) para el selector de filtro. */
  private readonly citiesResource = httpResource<string[]>(() =>
    this.gymsService.adminCitiesRequest(),
  );

  readonly cities = deriveCities(this.citiesResource).cities;
  readonly citiesError = deriveCities(this.citiesResource).citiesError;

  readonly gyms = computed(() => this.listResource.value()?.content ?? []);
  readonly totalPages = computed(() => this.listResource.value()?.totalPages ?? 0);
  readonly loading = computed(() => this.listResource.isLoading());
  readonly error = computed(() => this.listResource.status() === 'error');

  /** Mensaje del estado vacío, sensible a los filtros aplicados. */
  readonly emptyMessage = computed(() => {
    const query = this.query();
    if (query.search.trim()) {
      return `No hay gimnasios que coincidan con «${query.search.trim()}».`;
    }
    if (query.city) {
      return `No hay gimnasios en ${query.city}.`;
    }
    if (query.status) {
      return `No hay gimnasios en estado ${query.status.toLowerCase()}.`;
    }
    return 'No hay gimnasios que mostrar.';
  });

  constructor() {
    // Debounce del término de búsqueda sin `setTimeout` manual: la suscripción muere
    // con el componente, así que una búsqueda pendiente no dispara peticiones huérfanas.
    this.searchTerms
      .pipe(
        debounceTime(SEARCH_DEBOUNCE_MS),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((term) => this.applyFilters({ search: term, page: 0 }));
  }

  /**
   * Escribe un término de búsqueda: resetea a la página 0 de inmediato para que el
   * paginador refleje el estado del filtro, pero la petición se aplica con debounce.
   */
  onSearchInput(event: Event): void {
    const term = (event.target as HTMLInputElement).value;
    this.search.set(term);
    this.searchTerms.next(term);
  }

  /** Filtra por estado: resetea a la página 0 y consulta al instante. */
  onStatusChange(status: GymStatus | undefined): void {
    this.statusFilter.set(status);
    this.applyFilters({ status, page: 0 });
  }

  /** Filtra por ciudad: resetea a la página 0 y consulta al instante. */
  onCityChange(city: string): void {
    this.cityFilter.set(city);
    this.applyFilters({ city, page: 0 });
  }

  /** Navega a una página conservando los filtros activos (lo dispara el paginador). */
  gotoPage(page: number): void {
    this.applyFilters({ page });
  }

  /**
   * Reescribe la consulta con los valores dados, sobre los filtros activos.
   * Cualquier cambio de filtro llega siempre con `page: 0` desde sus llamadores,
   * de modo que la paginación nunca queda fuera del rango del nuevo resultado.
   */
  private applyFilters(change: Partial<AdminGymsQuery>): void {
    const next = { ...this.query(), ...change };
    this.query.set(next);
    // La señal `page` alimenta el paginador: se sincroniza con la consulta para que
    // el reset a página 0 de los filtros se refleje también en el componente.
    this.page.set(next.page);
  }

  async changeStatus(gym: Gym, status: GymStatus): Promise<void> {
    try {
      await firstValueFrom(this.gymsService.changeStatus(gym.id, status));
      // Recarga conservando filtros y página activos: el gimnasio puede dejar de
      // cumplir el filtro de estado aplicado y desaparecer de la página actual.
      this.listResource.reload();
      this.snackBar.open(`Gimnasio ${status.toLowerCase()}`, 'Cerrar', { duration: 4000 });
    } catch {
      this.snackBar.open('No se pudo cambiar el estado', 'Cerrar', { duration: 6000 });
    }
  }

  edit(gym: Gym): void {
    void this.router.navigate(['/nuevo'], { queryParams: { edit: gym.id } });
  }
}
