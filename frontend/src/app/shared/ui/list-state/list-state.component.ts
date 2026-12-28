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
  templateUrl: './list-state.component.html',
  styleUrl: './list-state.component.scss',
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
