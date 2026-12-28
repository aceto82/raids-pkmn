import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject } from '@angular/core';
import { HttpResourceRequest, httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';

import type { GymPageResponse } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { createGymListQuery } from '@features/gyms/gym-list-query';
import { PAGE_SIZE } from '@core/http/list-params';
import { deriveCities } from '@core/http/cities-resource';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';
import { PagerComponent } from '@shared/ui/pager/pager.component';

/** Consulta del listado propio que dispara el fetch. */
interface MyGymsQuery {
  city: string;
  search: string;
  page: number;
}

/**
 * Vista "Mis gyms": gimnasios creados por el usuario autenticado, con su
 * estado. Lista paginada y filtrable por búsqueda (nombre o dirección) y
 * ciudad (change my-gyms-filters-and-pagination), reutilizando el andamiaje
 * de consulta compartido con el panel de administración.
 */
@Component({
  selector: 'app-my-gyms',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    RouterLink,
    ListStateComponent,
    PagerComponent,
  ],
  templateUrl: './my-gyms.component.html',
  styleUrl: './my-gyms.component.scss',
})
export class MyGymsComponent {
  private readonly gymsService = inject(GymsService);
  private readonly destroyRef = inject(DestroyRef);

  /** Andamiaje de consulta compartido (debounce del buscador y reseteo de página). */
  private readonly listQuery = createGymListQuery<MyGymsQuery>(this.destroyRef, {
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
    return this.gymsService.myGymsRequest(query.page, PAGE_SIZE, {
      city: query.city || undefined,
      search: query.search.trim() || undefined,
    });
  });

  /** Listado paginado; se cancela solo al destruir el componente. */
  private readonly listResource = httpResource<GymPageResponse>(() => this.listRequest());

  /** Ciudades propias del usuario (todos los estados) para el selector de filtro. */
  private readonly citiesResource = httpResource<string[]>(() =>
    this.gymsService.myCitiesRequest(),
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
    return 'Todavía no has creado ningún gimnasio.';
  });

  /**
   * Escribe un término de búsqueda: resetea a la página 0 de inmediato para que el
   * paginador refleje el estado del filtro, pero la petición se aplica con debounce.
   */
  onSearchInput(event: Event): void {
    const term = (event.target as HTMLInputElement).value;
    this.listQuery.onSearchInput(term);
  }

  /** Filtra por ciudad: resetea a la página 0 y consulta al instante. */
  onCityChange(city: string): void {
    this.listQuery.applyFilters({ city, page: 0 });
  }

  /** Navega a una página conservando los filtros activos (lo dispara el paginador). */
  gotoPage(page: number): void {
    this.listQuery.applyFilters({ page });
  }
}
