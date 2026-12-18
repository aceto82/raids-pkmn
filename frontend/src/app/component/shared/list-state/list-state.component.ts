import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

/**
 * Variantes del estado de una lista: `loading` muestra el spinner, `error`
 * el ícono de error y `empty` el ícono de vacío con mensaje (y hint opcional).
 * Extraído de `GymsComponent`/`RaidsComponent` (change extract-frontend-subcomponents).
 */
export type ListStateVariant = 'loading' | 'error' | 'empty';

/**
 * Estado transitorio de un listado (carga, error o vacío), unificado para
 * los listados de gimnasios y raids: spinner centrado, ícono grande, mensaje
 * y hint opcional bajo el mensaje.
 */
@Component({
  selector: 'app-list-state',
  standalone: true,
  imports: [MatIconModule, MatProgressSpinnerModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (variant() === 'loading') {
      <div class="state">
        <mat-spinner diameter="40" class="spinner"></mat-spinner>
      </div>
    } @else {
      <div
        class="state"
        [class.error]="variant() === 'error'"
        [class.empty]="variant() === 'empty'"
      >
        <mat-icon class="state-icon" aria-hidden="true">{{ icon() }}</mat-icon>
        <p>{{ message() }}</p>
        @if (hint()) {
          <p class="state-hint">{{ hint() }}</p>
        }
      </div>
    }
  `,
  styles: `
    .state {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
      padding: 48px 16px;
      text-align: center;
      opacity: 0.85;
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
    .state-hint {
      font-size: 0.85rem;
      opacity: 0.7;
    }
    .spinner {
      color: var(--mat-sys-primary);
    }
  `,
})
export class ListStateComponent {
  /** Variante visual: spinner, error o vacío. */
  readonly variant = input<ListStateVariant>('empty');

  /** Nombre del ícono de mat-icon para las variantes error/empty. */
  readonly icon = input<string>('search_off');

  /** Mensaje principal del estado. */
  readonly message = input<string>('');

  /** Texto secundario opcional bajo el mensaje. */
  readonly hint = input<string>('');
}
