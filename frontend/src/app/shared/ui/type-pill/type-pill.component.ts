import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import {
  pokemonTypeColor,
  pokemonTypeLabel,
  typeIconUrl,
  typeTextColor,
} from '@shared/utils/pokemon-type-colors';

/**
 * Chip de tipo Pokémon reutilizable (badge de tipo, nodo 3003:6904:2512):
 * fondo con el color oficial del tipo, etiqueta en español e icono del tipo.
 *
 * Resuelve color, etiqueta e icono desde `pokemon-type-colors.ts` para que los
 * consumidores solo pasen el tipo. El input es `string` porque los modelos
 * (`Pokemon.types`, `Raid.bossTypes`) llegan del backend como `string[]`; los
 * tipos desconocidos caen en el fallback gris, igual que los helpers previos.
 */
@Component({
  selector: 'app-type-pill',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './type-pill.component.html',
  styleUrl: './type-pill.component.scss',
})
export class TypePillComponent {
  /** Nombre del tipo en inglés, como lo devuelve el backend (p. ej. 'fire'). */
  readonly type = input.required<string>();

  /** Color de fondo del chip; fallback gris para tipos desconocidos. */
  readonly color = computed(() => pokemonTypeColor(this.type()));

  /** Etiqueta en español; si el tipo no está mapeado, se muestra el nombre. */
  readonly label = computed(() => pokemonTypeLabel(this.type()));

  /** Color del texto según la luminancia del color del tipo. */
  readonly textColor = computed(() => typeTextColor(this.color()));

  /** URL del icono del tipo servido por el backend. */
  readonly icon = computed(() => typeIconUrl(this.type()));
}
