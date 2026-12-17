import {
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
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatRippleModule } from '@angular/material/core';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';

import { Gym } from '../../models/gym';
import { GymsService } from '../../service/gyms.service';
import { GymSelectionService } from '../../service/gym-selection.service';
import { GymsListStore } from '../../store/gyms-list.store';

/**
 * Página inicial: lista los gimnasios, permite buscarlos por nombre o dirección y
 * seleccionar uno para pasar al formulario de la raid.
 */
@Component({
  selector: 'app-gyms',
  standalone: true,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatRippleModule,
    MatIconModule,
    MatSnackBarModule,
  ],
  template: `
    <div class="gyms-page">
      <header class="page-header">
        <h1>Gimnasios</h1>
        <p class="page-subtitle">Selecciona un gimnasio para crear el texto de la raid.</p>
      </header>

      <!-- Barra de búsqueda al patrón del nodo de Figma (Raycast 3003:743):
           sin label flotante, solo placeholder y badge de atajo a la derecha. -->
      <mat-form-field class="search-field" appearance="outline">
        <input
          matInput
          #searchInput
          id="gym-search"
          [value]="search()"
          (input)="onSearchInput($event)"
          placeholder="Nombre o dirección"
          aria-label="Buscar gimnasio"
          autocomplete="off"
        />
        <div matSuffix class="search-keys" aria-hidden="true">
          <span class="search-key">{{ keySymbol() }}</span>
          <span class="search-key">K</span>
        </div>
      </mat-form-field>

      @if (loading()) {
        <div class="state">
          <mat-spinner diameter="40" class="spinner"></mat-spinner>
        </div>
      } @else if (error()) {
        <div class="state error">
          <mat-icon class="state-icon" aria-hidden="true">cloud_off</mat-icon>
          <p>No se pudo cargar la lista de gimnasios.</p>
        </div>
      } @else if (gyms().length === 0) {
        <div class="state empty">
          <mat-icon class="state-icon" aria-hidden="true">search_off</mat-icon>
          @if (search()) {
            <p>No hay gimnasios que coincidan con «{{ search() }}».</p>
          } @else {
            <p>No hay gimnasios disponibles.</p>
          }
        </div>
      } @else {
        <div class="gym-grid">
          @for (gym of gyms(); track gym.id) {
            <mat-card matRipple class="gym-card" (click)="select(gym)">
              <div class="gym-head">
                <span class="gym-icon" aria-hidden="true">
                  <mat-icon>place</mat-icon>
                </span>
                <h2 class="gym-title">{{ gym.name }}</h2>
                <button class="gym-select" (click)="select(gym); $event.stopPropagation()">
                  Seleccionar
                </button>
              </div>
              <p class="gym-desc">{{ gym.address }}</p>
              <div class="gym-meta">
                <span class="meta-item">
                  <mat-icon class="meta-icon" aria-hidden="true">location_city</mat-icon>
                  {{ gym.city }}
                </span>
                <!-- Coordenadas fusionadas con el botón de copiado:
                     el texto visible son las coordenadas y el tooltip
                     es "Copiar coordenadas" (title + aria-label). -->
                <button
                  type="button"
                  class="meta-item meta-copy"
                  title="Copiar coordenadas"
                  aria-label="Copiar coordenadas"
                  (click)="copyCoordinates(gym); $event.stopPropagation()"
                >
                  <mat-icon class="meta-icon" aria-hidden="true">pin_drop</mat-icon>
                  {{ gym.coordinates.latitude }}, {{ gym.coordinates.longitude }}
                </button>
              </div>
            </mat-card>
          }
        </div>
        <!-- Paginador al estilo del diseño Raycast (nodo 3003:735):
             ventana de números, raya separadora, total y chevron prev/next. -->
        @if (totalPages() > 1) {
          <nav class="pager" aria-label="Paginación de gimnasios">
            <button
              class="pager-chevron"
              (click)="gotoPage(page() - 1)"
              [disabled]="page() === 0"
              aria-label="Página anterior"
            >
              <mat-icon>chevron_left</mat-icon>
            </button>
            @if (hasLeadingGap()) {
              <span class="pager-dash" aria-hidden="true"></span>
            }
            @for (p of pageWindow(); track p) {
              <button class="pager-number" [class.active]="p === page()" (click)="gotoPage(p)">
                {{ p + 1 }}
              </button>
            }
            @if (hasTrailingGap()) {
              <span class="pager-dash" aria-hidden="true"></span>
              <button class="pager-number" (click)="gotoPage(totalPages() - 1)">
                {{ totalPages() }}
              </button>
            }
            <button
              class="pager-chevron"
              (click)="gotoPage(page() + 1)"
              [disabled]="page() === totalPages() - 1"
              aria-label="Página siguiente"
            >
              <mat-icon>chevron_right</mat-icon>
            </button>
          </nav>
        }
      }
    </div>
  `,
  styles: [
    `
      .gyms-page {
        max-width: var(--rp-page-max-width);
        margin: 0 auto;
        padding: var(--rp-page-padding);
      }
      .page-header {
        margin-bottom: 20px;
      }
      .page-header h1 {
        margin: 0 0 4px;
        font-size: 1.75rem;
        font-weight: 700;
        letter-spacing: 0.2px;
      }
      .page-subtitle {
        margin: 0;
        opacity: 0.75;
        font-size: 0.95rem;
      }
      .search-field {
        width: 100%;
        margin-bottom: 20px;
      }

      /* Badge de atajo del nodo Raycast: 20x20, radio 4px, fondo semitransparente
       y texto apagado (ambos temas vía tokens --rp-*). */
      .search-keys {
        display: flex;
        gap: 6px;
        align-items: center;
      }
      .search-key {
        width: 20px;
        height: 20px;
        border-radius: 4px;
        background: var(--rp-surface-strong);
        color: var(--rp-text-muted);
        font:
          500 11px 'Inter',
          'Roboto',
          sans-serif;
        display: flex;
        align-items: center;
        justify-content: center;
      }

      /* Paginador Raycast: página activa como cuadrado relleno, inactivas
       en texto apagado, raya separadora y chevrons en los extremos. */
      .pager {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 8px;
        margin-top: 24px;
      }
      .pager-number {
        min-width: 32px;
        height: 32px;
        padding: 0 8px;
        border: none;
        border-radius: var(--rp-radius-sm);
        background: transparent;
        color: var(--rp-text-muted);
        font:
          500 14px 'Inter',
          'Roboto',
          sans-serif;
        cursor: pointer;
      }
      .pager-number:hover {
        color: var(--rp-text);
      }
      .pager-number.active {
        background: var(--rp-surface-strong);
        color: var(--rp-text);
      }
      .pager-dash {
        width: 40px;
        height: 2px;
        border-radius: 1px;
        background: var(--rp-outline);
      }
      .pager-chevron {
        display: flex;
        align-items: center;
        justify-content: center;
        border: none;
        background: transparent;
        color: var(--rp-text-muted);
        cursor: pointer;
      }
      .pager-chevron:hover:not(:disabled) {
        color: var(--rp-text);
      }
      .pager-chevron:disabled {
        opacity: 0.35;
        cursor: default;
      }

      /* Grid responsivo: 1 columna en móvil, 2 en escritorio (D2). */
      .gym-grid {
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
        gap: 16px;
      }

      /* Card completa (variante B del diseño Raycast 3003:974): ícono + título
       + acción arriba, descripción y fila de métricas abajo, contra los
       tokens fractal (ambos temas). */
      .gym-card {
        position: relative;
        cursor: pointer;
        border-radius: var(--rp-radius-md);
        background: var(--rp-surface);
        border: 1px solid var(--rp-outline);
        box-shadow: var(--rp-elevation-1);
        padding: 20px 24px;
        transition:
          box-shadow var(--rp-transition-normal),
          transform var(--rp-transition-normal);
        overflow: hidden;
      }

      /* Hover: elevación + desplazamiento, solo en dispositivos con mouse. */
      @media (hover: hover) {
        .gym-card:hover {
          box-shadow: var(--rp-elevation-2);
          transform: translateY(-2px);
        }
      }

      /* Click: pulsación breve antes de ejecutar la acción. */
      .gym-card:active {
        transform: scale(0.99);
        box-shadow: var(--rp-elevation-1);
      }

      .gym-head {
        display: flex;
        align-items: center;
        gap: 16px;
      }

      /* Ícono de acento (D2): el modelo Gym no expone color de equipo, así que
       el indicador discreto del acento vive en el ícono. */
      .gym-icon {
        flex: none;
        width: 32px;
        height: 32px;
        border-radius: 8px;
        background: linear-gradient(135deg, #8b5cf6, var(--rp-accent));
        display: flex;
        align-items: center;
        justify-content: center;
        color: #ffffff;
      }
      .gym-icon mat-icon {
        font-size: 18px;
        width: 18px;
        height: 18px;
      }

      .gym-title {
        margin: 0;
        flex: 1;
        font-size: 16px;
        font-weight: 600;
        color: var(--rp-text);
      }

      .gym-select {
        flex: none;
        border: none;
        border-radius: var(--rp-radius-sm);
        background: var(--rp-surface-strong);
        color: var(--rp-text);
        padding: 8px 18px;
        font:
          500 14px 'Inter',
          'Roboto',
          sans-serif;
        letter-spacing: 0.2px;
        cursor: pointer;
      }

      .gym-desc {
        margin: 12px 0 0;
        font-size: 15px;
        color: var(--rp-text-muted);
      }

      .gym-meta {
        margin: 16px 0 0;
        display: flex;
        align-items: center;
        gap: 24px;
      }
      .meta-item {
        display: flex;
        align-items: center;
        gap: 6px;
        font-size: 13px;
        color: var(--rp-text-muted);
        font-variant-numeric: tabular-nums;
      }
      .meta-icon {
        font-size: 16px;
        width: 16px;
        height: 16px;
        opacity: 0.8;
      }

      /* Coordenadas como botón de copiado: aspecto muted del meta
       (heredado de .meta-item) con hover que aclara el texto. */
      .meta-copy {
        margin-left: auto;
        border: none;
        background: transparent;
        cursor: pointer;
        transition: color 0.15s ease;
      }
      .meta-copy:hover {
        color: var(--rp-text);
      }
      .state {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 12px;
        padding: 48px 0;
        text-align: center;
      }
      .state p {
        margin: 0;
      }
      .state-icon {
        font-size: 48px;
        width: 48px;
        height: 48px;
        opacity: 0.5;
      }
      .state.error .state-icon {
        color: var(--mat-sys-error);
        opacity: 0.8;
      }
      .state.error,
      .state.empty {
        color: var(--mat-sys-on-surface);
        opacity: 0.85;
      }
      .spinner {
        color: var(--mat-sys-primary);
      }
    `,
  ],
})
export class GymsComponent {
  gymsService = inject(GymsService);
  gymSelection = inject(GymSelectionService);
  router = inject(Router);
  clipboard = inject(Clipboard);
  snackBar = inject(MatSnackBar);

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
   * Navega a una página de la paginación del listado.
   */
  gotoPage(page: number): void {
    this.store.setPage(page);
    this.loadGyms();
  }

  /** Ventana de hasta 5 números de página centrada en la actual. */
  pageWindow = computed(() => {
    const total = this.totalPages();
    const start = Math.max(0, Math.min(this.page() - 2, total - 5));
    return Array.from({ length: Math.min(5, total) }, (_, i) => start + i);
  });

  /** Hay páginas ocultas antes de la ventana (raya separadora izquierda). */
  hasLeadingGap = computed(() => this.pageWindow().length > 0 && this.pageWindow()[0] > 0);

  /** Hay páginas ocultas después de la ventana (raya + total). */
  hasTrailingGap = computed(() => {
    const window = this.pageWindow();
    return window.length > 0 && window[window.length - 1] < this.totalPages() - 1;
  });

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

  /**
   * Copia las coordenadas del gimnasio al portapapeles.
   */
  copyCoordinates(gym: Gym): void {
    const text = `${gym.coordinates.latitude}, ${gym.coordinates.longitude}`;
    this.clipboard.copy(text);
    this.snackBar.open('Coordenadas copiadas al portapapeles');
  }
}
