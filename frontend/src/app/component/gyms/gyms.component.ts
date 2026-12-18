import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
  ViewChild,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { Router } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

import { Gym } from '../../models/gym';
import { GymsService } from '../../service/gyms.service';
import { GymSelectionService } from '../../service/gym-selection.service';
import { GymsListStore } from '../../store/gyms-list.store';
import { GymCardComponent } from './gym-card/gym-card.component';
import { ListStateComponent } from '../shared/list-state/list-state.component';
import { PagerComponent } from '../shared/pager/pager.component';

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
    GymCardComponent,
    ListStateComponent,
    PagerComponent,
  ],
  templateUrl: './gyms.component.html',
  styleUrl: './gyms.component.scss',
})
export class GymsComponent {
  gymsService = inject(GymsService);
  gymSelection = inject(GymSelectionService);
  router = inject(Router);

  @ViewChild('searchInput', { static: true }) searchInput?: ElementRef<HTMLInputElement>;

  /** Detección de plataforma para el badge del atajo (⌘ en macOS, Ctrl en el resto). */
  private readonly isMac =
    typeof navigator !== 'undefined' && /Mac|iP(hone|ad|od)/.test(navigator.userAgent);

  /** Símbolo de la tecla modificadora mostrado en el badge. */
  keySymbol = () => (this.isMac ? '⌘' : 'Ctrl');

  /** Atajo global Ctrl+K / Cmd+K para enfocar la búsqueda (patrón Raycast). */
  @HostListener('document:keydown', ['$event'])
  onGlobalKeydown(event: KeyboardEvent): void {
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
      event.preventDefault();
      this.searchInput?.nativeElement.focus();
    }
  }

  /** Registros por página por defecto del listado (change paginate-gyms-list). */
  private static readonly PAGE_SIZE = 8;

  /** Retardo del debounce de búsqueda antes de consultar el servidor (ms). */
  private static readonly SEARCH_DEBOUNCE_MS = 300;

  private readonly store = inject(GymsListStore);

  /** Estado del listado conservado en el store entre navegaciones (change restore-gyms-list-state). */
  readonly search = this.store.search;
  readonly page = this.store.page;
  readonly gyms = this.store.gyms;
  readonly totalPages = this.store.totalPages;

  /** Estados transitorios de carga: solo tienen sentido durante un fetch real. */
  loading = signal(true);
  error = signal(false);

  /** Mensaje del estado vacío, sensible al término de búsqueda activo. */
  readonly emptyMessage = computed(() =>
    this.search()
      ? `No hay gimnasios que coincidan con «${this.search()}».`
      : 'No hay gimnasios disponibles.',
  );

  private searchTimer?: ReturnType<typeof setTimeout>;

  constructor() {
    // Si hay una vista anterior conservada, se restaura sin re-disparar el fetch.
    if (this.store.hasCache()) {
      this.loading.set(false);
    } else {
      this.loadGyms();
    }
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
    // setSearch resetea la página a 0 (requisito "Búsqueda reinicia la paginación").
    this.store.setSearch((event.target as HTMLInputElement).value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => this.loadGyms(), GymsComponent.SEARCH_DEBOUNCE_MS);
  }

  /**
   * Navega a una página de la paginación del listado (lo dispara el
   * PagerComponent vía su output `pageChange`).
   */
  gotoPage(page: number): void {
    this.store.setPage(page);
    this.loadGyms();
  }

  private loadGyms(): void {
    this.loading.set(true);
    this.error.set(false);
    this.gymsService
      .listGyms(this.page(), GymsComponent.PAGE_SIZE, this.search().trim() || undefined)
      .subscribe({
        next: (response) => {
          // Reemplaza el estado conservado con la respuesta fresca del servidor.
          this.store.setResults(response.content, this.page(), response.totalPages);
          this.loading.set(false);
        },
        error: () => {
          // El estado conservado no se toca: se mantiene la última vista válida.
          this.error.set(true);
          this.loading.set(false);
        },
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
