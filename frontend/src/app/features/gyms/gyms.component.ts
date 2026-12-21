import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpResourceRequest, httpResource } from '@angular/common/http';
import { Router } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';

import type { Gym, GymPageResponse } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { GymSelectionService } from '@features/gyms/gym-selection.service';
import { GymsListStore } from '@features/gyms/gyms-list.store';
import { GymCardComponent } from './gym-card/gym-card.component';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';
import { PagerComponent } from '@shared/ui/pager/pager.component';

/**
 * Detecta macOS para el badge del atajo (⌘ en macOS, Ctrl en el resto).
 *
 * `userAgentData.platform` es la fuente fiable en Chromium; Safari y Firefox no
 * exponen User-Agent Client Hints, así que se usa el regex sobre `userAgent`
 * como fallback. El cast estructural es necesario porque la lib DOM de TypeScript
 * ya no declara `userAgentData`.
 */
function isMacPlatform(): boolean {
  if (typeof navigator === 'undefined') {
    return false;
  }
  const { userAgentData } = navigator as Navigator & { userAgentData?: { platform?: string } };
  return userAgentData?.platform === 'macOS' || /Mac|iP(hone|ad|od)/.test(navigator.userAgent);
}

/**
 * Consulta del listado que dispara el fetch: el término de búsqueda (ya con debounce)
 * y la página a pedir. Separada del store para que el debounce no atrase el reset de
 * paginación que hace `setSearch`.
 */
interface GymsQuery {
  search: string;
  city: string;
  page: number;
}

/**
 * Página inicial: lista los gimnasios, permite buscarlos por nombre o dirección y
 * seleccionar uno para pasar al formulario de la raid.
 */
@Component({
  selector: 'app-gyms',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    GymCardComponent,
    ListStateComponent,
    PagerComponent,
  ],
  templateUrl: './gyms.component.html',
  styleUrl: './gyms.component.scss',
  host: {
    '(document:keydown)': 'onGlobalKeydown($event)',
  },
})
export class GymsComponent {
  // No se usan en el template: pasan a `private readonly` (higiene de encapsulación,
  // punto 8 de la revisión consolidada).
  private readonly gymsService = inject(GymsService);
  private readonly gymSelection = inject(GymSelectionService);
  private readonly router = inject(Router);

  // Signal query (convención Angular 22): se actualiza sola tras el primer cycle de
  // change detection; el único consumidor es el handler del atajo, posterior al render.
  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');

  /** Detección de plataforma para el badge del atajo (⌘ en macOS, Ctrl en el resto). */
  private readonly isMac = isMacPlatform();

  /** Símbolo de la tecla modificadora mostrado en el badge. */
  keySymbol = () => (this.isMac ? '⌘' : 'Ctrl');

  /** Atajo global Ctrl+K / Cmd+K para enfocar la búsqueda (patrón Raycast). */
  onGlobalKeydown(event: KeyboardEvent): void {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
      event.preventDefault();
      this.searchInput()?.nativeElement.focus();
    }
  }

  /** Registros por página por defecto del listado (change paginate-gyms-list). */
  private static readonly PAGE_SIZE = 8;

  /** Retardo del debounce de búsqueda antes de consultar el servidor (ms). */
  private static readonly SEARCH_DEBOUNCE_MS = 300;

  private readonly store = inject(GymsListStore);
  private readonly destroyRef = inject(DestroyRef);

  /** Estado del listado conservado en el store entre navegaciones (change restore-gyms-list-state). */
  readonly search = this.store.search;
  readonly city = this.store.city;
  readonly page = this.store.page;
  readonly gyms = this.store.gyms;
  readonly totalPages = this.store.totalPages;

  /**
   * Consulta que dispara el fetch. `null` mientras se restaura la vista conservada:
   * la request condicional devuelve `undefined` y no hay fetch en el restore
   * (decisión D3, requisito "restaurar sin re-disparar el fetch").
   */
  private readonly query = signal<GymsQuery | null>(
    this.store.hasCache()
      ? null
      : { search: this.store.search(), city: this.store.city(), page: this.store.page() },
  );

  /** Términos de búsqueda tecleados, antes de aplicar el debounce. */
  private readonly searchTerms = new Subject<string>();

  /**
   * Petición del listado. Se construye en un `computed` para que su referencia solo
   * cambie cuando cambian búsqueda o página: `httpResource` compara la petición por
   * identidad, así que la respuesta fresca que reescribe el store no re-dispara fetching.
   */
  private readonly listRequest = computed<HttpResourceRequest | undefined>(() => {
    const query = this.query();
    if (query === null) {
      return undefined;
    }
    return this.gymsService.listGymsRequest(
      query.page,
      GymsComponent.PAGE_SIZE,
      query.search.trim() || undefined,
      query.city || undefined,
    );
  });

  /** Ciudades del catálogo para el selector de filtro (change add-city-catalog-and-filters). */
  private readonly citiesResource = httpResource<string[]>(() =>
    this.gymsService.listCitiesRequest(),
  );

  // En error, `value()` lanzaría: se devuelve vacío y `citiesError` avisa.
  readonly cities = computed<string[]>(() =>
    this.citiesResource.status() === 'error' ? [] : (this.citiesResource.value() ?? []),
  );

  readonly citiesError = computed(() => this.citiesResource.status() === 'error');

  /** Listado paginado; se cancela solo al destruir el componente. */
  private readonly listResource = httpResource<GymPageResponse>(() => this.listRequest());

  /** Estados transitorios de carga: solo tienen sentido durante un fetch real. */
  readonly loading = computed(() => this.listResource.isLoading());

  readonly error = computed(() => this.listResource.status() === 'error');

  /** Mensaje del estado vacío, sensible al término de búsqueda activo. */
  readonly emptyMessage = computed(() =>
    this.search()
      ? `No hay gimnasios que coincidan con «${this.search()}».`
      : 'No hay gimnasios disponibles.',
  );

  constructor() {
    // Debounce del término de búsqueda sin `setTimeout` manual: la suscripción muere
    // con el componente, así que una búsqueda pendiente no dispara peticiones huérfanas
    // ni actualiza el estado después de abandonar la pantalla (requisito nuevo de la
    // spec `frontend`, punto 8 de la revisión).
    this.searchTerms
      .pipe(
        debounceTime(GymsComponent.SEARCH_DEBOUNCE_MS),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((term) => this.query.set({ search: term, city: this.store.city(), page: 0 }));

    // La respuesta fresca del servidor reemplaza el estado conservado. La página se lee
    // de la propia respuesta (`pageNumber`) para no depender de la señal local.
    effect(() => {
      if (!this.listResource.hasValue()) {
        return;
      }
      const response = this.listResource.value();
      this.store.setResults(response.content, response.pageNumber, response.totalPages);
    });

    // Restaura la posición de scroll de forma suave cuando el DOM ya está renderizado.
    afterNextRender(() => {
      const scrollY = this.store.scrollY();
      if (this.store.hasCache() && scrollY > 0) {
        window.scrollTo({ top: scrollY, behavior: 'smooth' });
      }
    });
  }

  /**
   * Escribe un término de búsqueda en servidor: resetea a la página 0 y
   * aplica debounce para no disparar una petición por tecla.
   */
  onSearchInput(event: Event): void {
    const term = (event.target as HTMLInputElement).value;
    // setSearch resetea la página a 0 de inmediato (requisito "Búsqueda reinicia la
    // paginación"); solo la petición se aplica con debounce.
    this.store.setSearch(term);
    this.searchTerms.next(term);
  }

  /**
   * Navega a una página de la paginación del listado (lo dispara el
   * PagerComponent vía su output `pageChange`).
   */
  gotoPage(page: number): void {
    this.store.setPage(page);
    // La paginación no se debatea: se consulta al instante con la búsqueda y ciudad activas.
    this.query.set({ search: this.store.search(), city: this.store.city(), page });
  }

  /**
   * Filtra por ciudad: resetea a la página 0 y consulta al instante con la
   * búsqueda activa (requisito "Cambio de ciudad reinicia la paginación").
   */
  onCityChange(city: string): void {
    this.store.setCity(city);
    this.query.set({ search: this.store.search(), city, page: 0 });
  }

  /**
   * Selecciona un gimnasio: lo guarda en el estado compartido y navega al formulario.
   * Guarda la posición de scroll antes de navegar (change restore-gyms-list-state):
   * al activarse la ruta el DOM del listado se reemplaza y el navegador ajusta
   * el scroll a 0, por lo que leerlo después (p. ej. en ngOnDestroy) daría 0.
   */
  select(gym: Gym): void {
    this.store.setScroll(window.scrollY);
    this.gymSelection.select(gym);
    this.router.navigate(['/formato']);
  }
}
