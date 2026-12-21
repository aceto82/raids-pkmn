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
  template: `
    @if (totalPages() > 1) {
      <nav class="pager" [attr.aria-label]="ariaLabel()">
        <button
          class="pager-chevron"
          (click)="pageChange.emit(page() - 1)"
          [disabled]="page() === 0"
          aria-label="Página anterior"
        >
          <mat-icon>chevron_left</mat-icon>
        </button>
        @if (hasLeadingGap()) {
          <span class="pager-dash" aria-hidden="true"></span>
        }
        @for (p of pageWindow(); track p) {
          <button class="pager-number" [class.active]="p === page()" (click)="pageChange.emit(p)">
            {{ p + 1 }}
          </button>
        }
        @if (hasTrailingGap()) {
          <span class="pager-dash" aria-hidden="true"></span>
          <button class="pager-number" (click)="pageChange.emit(totalPages() - 1)">
            {{ totalPages() }}
          </button>
        }
        <button
          class="pager-chevron"
          (click)="pageChange.emit(page() + 1)"
          [disabled]="page() === totalPages() - 1"
          aria-label="Página siguiente"
        >
          <mat-icon>chevron_right</mat-icon>
        </button>
      </nav>
    }
  `,
  styles: `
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
  `,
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
