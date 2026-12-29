import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';

/**
 * Barra de filtros compartida por los listados de raids y gimnasios: selector
 * de ciudad y filtro "Cerca de mí" con selector de radio (excluyentes entre
 * sí; la exclusividad y los resets de paginación los aplica el caller).
 *
 * Componente presentacional: no conoce servicios ni stores; recibe las
 * señales de filtro como inputs y reacciona a los outputs `cityChange`,
 * `nearbyToggle` y `radiusChange`. Extraído por la duplicación literal entre
 * `RaidsComponent` y `GymsComponent` (mismo patrón que `PagerComponent`).
 *
 * El host usa `display: contents` para que los campos participen del flex de
 * la barra del padre; los ids se construyen con `idPrefix` para mantener los
 * selectores que consultan los tests de cada listado.
 */
@Component({
  selector: 'app-list-filters',
  standalone: true,
  imports: [MatCheckboxModule, MatFormFieldModule, MatSelectModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './list-filters.component.html',
  styleUrl: './list-filters.component.scss',
})
export class ListFiltersComponent {
  /** Ciudades del catálogo para el selector de filtro. */
  readonly cities = input.required<string[]>();
  /** Ciudad activa en el filtro; cadena vacía = sin filtro. */
  readonly city = input.required<string>();
  /** El filtro de cercanía está activo (posición obtenida). */
  readonly nearbyActive = input.required<boolean>();
  /** El toggle queda deshabilitado cuando la geolocalización no está disponible o el permiso fue denegado. */
  readonly nearbyBlocked = input.required<boolean>();
  /** Radio activo del filtro de cercanía en km. */
  readonly radiusKm = input.required<number>();
  /** Radios elegibles del selector (la lista blanca del backend). */
  readonly radiusOptions = input.required<readonly number[]>();
  /** Prefijo de los ids de los controles (`raid` o `gym`). */
  readonly idPrefix = input.required<string>();
  /** Etiqueta aria del toggle de cercanía; cada listado usa la suya. */
  readonly nearbyAriaLabel = input.required<string>();

  /** Emite la ciudad elegida; el caller aplica el filtro y resetea la paginación. */
  readonly cityChange = output<string>();
  /** Emite la intención de activar/desactivar el filtro de cercanía. */
  readonly nearbyToggle = output<boolean>();
  /** Emite el radio elegido; el caller aplica el filtro y resetea la paginación. */
  readonly radiusChange = output<number>();
}
