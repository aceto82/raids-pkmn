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
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { Subject, debounceTime, distinctUntilChanged } from 'rxjs';

import type { Gym, GymPageResponse } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { GymSelectionService } from '@features/gyms/gym-selection.service';
import { GymsListStore } from '@features/gyms/gyms-list.store';
import { LocationStore, RADIUS_OPTIONS_KM } from '@core/geolocation/location.store';
import type { NearbyFilter } from '@core/geolocation/geolocation.service';
import { GymCardComponent } from './gym-card/gym-card.component';
import { NearbyGymsMapComponent } from './nearby-gyms-map/nearby-gyms-map.component';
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
  /** Filtro de cercanía activo; `null` sin filtro (change add-geolocation-distance-filter). */
  nearby: NearbyFilter | null;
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
    MatCheckboxModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSlideToggleModule,
    GymCardComponent,
    NearbyGymsMapComponent,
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

  /**
   * Estado de ubicación compartido con el listado de raids (change
   * add-geolocation-distance-filter): posición, radio y permiso del filtro
   * "Cerca de mí".
   */
  private readonly location = inject(LocationStore);

  /** Estado del listado conservado en el store entre navegaciones (change restore-gyms-list-state). */
  readonly search = this.store.search;
  readonly city = this.store.city;
  readonly page = this.store.page;
  readonly gyms = this.store.gyms;
  readonly totalPages = this.store.totalPages;

  /** El filtro de cercanía está activo (posición obtenida). */
  readonly nearbyActive = this.location.enabled;
  /** Posición del usuario para el mapa de cercanía. */
  readonly userPosition = this.location.position;
  /** Visibilidad del mapa de cercanía: abierto por defecto y solo de presentación. */
  readonly mapVisible = signal(true);
  /** Radio activo del filtro de cercanía en km. */
  readonly radiusKm = this.location.radiusKm;
  /** Radios elegibles del selector (la lista blanca del backend). */
  readonly radiusOptions = RADIUS_OPTIONS_KM;

  /**
   * El toggle queda deshabilitado cuando la geolocalización no está disponible
   * o el permiso fue denegado (requisitos "Permiso denegado" y "Geolocalización
   * no disponible"); el resto del listado sigue funcionando.
   */
  readonly nearbyBlocked = computed(
    () => !this.location.available() || this.location.permission() === 'denied',
  );

  /** Aviso mostrado cuando el filtro de cercanía no puede usarse; `null` si no aplica. */
  readonly nearbyWarning = computed<string | null>(() => {
    if (!this.location.available()) {
      return 'La geolocalización no está disponible en este contexto.';
    }
    if (this.location.permission() === 'denied') {
      return 'No pudimos obtener tu ubicación. Revisa los permisos de ubicación del navegador para usar «Cerca de mí».';
    }
    return null;
  });

  /**
   * Filtro de cercanía que viaja en la petición: `null` si el filtro no está
   * activo o aún no hay posición.
   */
  private currentNearby(): NearbyFilter | null {
    const position = this.location.position();
    if (!this.location.enabled() || position === null) {
      return null;
    }
    return {
      lat: position.latitude,
      lng: position.longitude,
      radiusKm: this.location.radiusKm(),
    };
  }

  /**
   * Consulta que dispara el fetch. `null` mientras se restaura la vista conservada:
   * la request condicional devuelve `undefined` y no hay fetch en el restore
   * (decisión D3, requisito "restaurar sin re-disparar el fetch"). La cache no se
   * restaura si el filtro de cercanía está activo: la lista conservada pudo
   * guardarse sin él y el toggle mostraría un estado inconsistente.
   */
  private readonly query = signal<GymsQuery | null>(
    this.store.hasCache() && this.currentNearby() === null
      ? null
      : {
          search: this.store.search(),
          city: this.store.city(),
          page: this.store.page(),
          nearby: this.currentNearby(),
        },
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
      query.nearby ?? undefined,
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

  /** Mensaje del estado vacío, sensible al filtro de cercanía y a la búsqueda. */
  readonly emptyMessage = computed(() => {
    if (this.nearbyActive()) {
      return 'No hay gimnasios dentro del radio seleccionado.';
    }
    return this.search()
      ? `No hay gimnasios que coincidan con «${this.search()}».`
      : 'No hay gimnasios disponibles.';
  });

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
      .subscribe((term) =>
        this.query.set({
          search: term,
          city: this.store.city(),
          page: 0,
          nearby: this.currentNearby(),
        }),
      );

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
    // La paginación no se debatea: se consulta al instante con los filtros activos.
    this.query.set({
      search: this.store.search(),
      city: this.store.city(),
      page,
      nearby: this.currentNearby(),
    });
  }

  /**
   * Filtra por ciudad: resetea a la página 0 y consulta al instante con la
   * búsqueda activa (requisito "Cambio de ciudad reinicia la paginación").
   */
  onCityChange(city: string): void {
    this.store.setCity(city);
    this.query.set({
      search: this.store.search(),
      city,
      page: 0,
      nearby: this.currentNearby(),
    });
  }

  /**
   * Activa o desactiva el filtro "Cerca de mí" (change add-geolocation-distance-filter).
   * Al activarse pide la ubicación al navegador; si el permiso es denegado o la
   * ubicación no está disponible, el store marca el estado y el toggle queda
   * deshabilitado con aviso. Los dos filtros son excluyentes: activar la
   * cercanía limpia la ciudad y viceversa el selector se deshabilita.
   *
   * @returns `true` si el filtro quedó activo tras la intención del usuario.
   */
  async onNearbyToggle(checked: boolean): Promise<boolean> {
    if (checked) {
      const activated = await this.location.activate();
      if (!activated) {
        return false;
      }
      this.store.setCity('');
      this.store.setPage(0);
      this.query.set({
        search: this.store.search(),
        city: '',
        page: 0,
        nearby: this.currentNearby(),
      });
      return true;
    }
    this.location.deactivate();
    this.store.setPage(0);
    this.query.set({
      search: this.store.search(),
      city: this.store.city(),
      page: 0,
      nearby: null,
    });
    return false;
  }

  /** Oculta o muestra el mapa de cercanía sin tocar el filtro de cercanía. */
  onMapToggle(checked: boolean): void {
    this.mapVisible.set(checked);
  }

  /**
   * Cambia el radio del filtro de cercanía: resetea la paginación a la página 0
   * y consulta de nuevo con el nuevo radio (requisito "Cambiar el radio reinicia
   * la paginación").
   */
  onRadiusChange(radiusKm: number): void {
    this.location.setRadius(radiusKm);
    this.store.setPage(0);
    this.query.set({
      search: this.store.search(),
      city: this.store.city(),
      page: 0,
      nearby: this.currentNearby(),
    });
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
