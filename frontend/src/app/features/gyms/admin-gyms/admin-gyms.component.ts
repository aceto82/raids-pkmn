import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { HttpResourceRequest, httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import type { Gym, GymPageResponse, GymStatus } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { createGymListQuery } from '@features/gyms/gym-list-query';
import { PAGE_SIZE } from '@core/http/list-params';
import { deriveCities } from '@core/http/cities-resource';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';
import { PagerComponent } from '@shared/ui/pager/pager.component';

/**
 * Consulta del listado admin que dispara el fetch: los tres filtros (con el
 * término de búsqueda ya aplicado con debounce) y la página a pedir.
 */
interface AdminGymsQuery {
  status: GymStatus | undefined;
  city: string;
  search: string;
  page: number;
}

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

  /** Andamiaje de consulta compartido (debounce del buscador y reseteo de página). */
  private readonly listQuery = createGymListQuery<AdminGymsQuery>(this.destroyRef, {
    status: undefined,
    city: '',
    search: '',
    page: 0,
  });

  /** Término de búsqueda tecleado, aún sin aplicar (se aplica con debounce). */
  readonly search = this.listQuery.search;
  /** Ciudad seleccionada (valor del select de filtro). */
  readonly cityFilter = computed(() => this.listQuery.query().city);
  /** Página actual del paginador (0-indexed). */
  readonly page = this.listQuery.page;

  /**
   * Petición del listado. Se construye en un `computed` para que su referencia
   * solo cambie cuando cambian los filtros o la página: `httpResource` compara la
   * petición por identidad, así que un `reload()` no re-dispara un fetch nuevo.
   */
  private readonly listRequest = computed<HttpResourceRequest>(() => {
    const query = this.listQuery.query();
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
    const query = this.listQuery.query();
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

  /**
   * Escribe un término de búsqueda: resetea a la página 0 de inmediato para que el
   * paginador refleje el estado del filtro, pero la petición se aplica con debounce.
   */
  onSearchInput(event: Event): void {
    const term = (event.target as HTMLInputElement).value;
    this.listQuery.onSearchInput(term);
  }

  /** Filtra por estado: resetea a la página 0 y consulta al instante. */
  onStatusChange(status: GymStatus | undefined): void {
    this.statusFilter.set(status);
    this.listQuery.applyFilters({ status, page: 0 });
  }

  /** Filtra por ciudad: resetea a la página 0 y consulta al instante. */
  onCityChange(city: string): void {
    this.listQuery.applyFilters({ city, page: 0 });
  }

  /** Navega a una página conservando los filtros activos (lo dispara el paginador). */
  gotoPage(page: number): void {
    this.listQuery.applyFilters({ page });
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
