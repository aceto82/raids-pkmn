import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/**
 * Paginador de listados en servidor (estilo Raycast, nodo 3003:735): ventana de
 * hasta 5 números centrada en la página actual, rayas separadoras cuando hay
 * páginas ocultas, último número siempre visible y chevrons prev/next.
 *
 * Componente presentacional: no conoce el servicio ni el store; el caller pasa
 * la página y el total, y reacciona al output `pageChange` (acotando el rango
 * si lo necesita). Extraído por la duplicación literal entre GymsComponent y
 * RaidsComponent (change extract-frontend-subcomponents).
 */
@Component({
  selector: 'app-pager',
  standalone: true,
  imports: [MatIconModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './pager.component.html',
  styleUrl: './pager.component.scss',
})
export class PagerComponent {
  /** Página visible actual (0-based). */
  readonly page = input.required<number>();
  /** Total de páginas del listado paginado en servidor. */
  readonly totalPages = input.required<number>();
  /** Etiqueta aria del nav; cada listado usa la suya ("Paginación de raids"…). */
  readonly ariaLabel = input('Paginación');
  /** Emite la página destino pedida; el caller decide cómo acotarla y recargar. */
  readonly pageChange = output<number>();

  /** Ventana de hasta 5 números de página centrada en la actual. */
  readonly pageWindow = computed(() => {
    const total = this.totalPages();
    const start = Math.max(0, Math.min(this.page() - 2, total - 5));
    return Array.from({ length: Math.min(5, total) }, (_, i) => start + i);
  });

  /** Hay páginas ocultas antes de la ventana (raya separadora izquierda). */
  readonly hasLeadingGap = computed(() => this.pageWindow().length > 0 && this.pageWindow()[0] > 0);

  /** Hay páginas ocultas después de la ventana (raya + total). */
  readonly hasTrailingGap = computed(() => {
    const window = this.pageWindow();
    return window.length > 0 && window[window.length - 1] < this.totalPages() - 1;
  });
}
