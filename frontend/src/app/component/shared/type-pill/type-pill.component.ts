import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
  typeIconUrl,
  typeTextColor,
} from '../../../models/pokemon-type-colors';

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
  template: `
    <span class="type-pill" [style.background]="color()" [style.color]="textColor()">
      <span class="type-pill-icon"><img [src]="icon()" alt="" /></span>
      <span class="type-pill-label">{{ label() }}</span>
    </span>
  `,
  styles: `
    /* Chip de tipo Pokémon: fondo con el color del tipo (mismo criterio que el
     header del gym), etiqueta en español e icono del tipo (badge, nodo
     3003:6904:2512). Los colores y las etiquetas viven en
     models/pokemon-type-colors.ts. Variante unificada: la geometría del gym
     (gap 6px, font-size 0.85rem, icono 24px) citada en el design. */
    .type-pill {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 4px 12px 4px 4px;
      border-radius: var(--rp-radius-pill);
      font-weight: 600;
      font-size: 0.85rem;
    }
    .type-pill-icon {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 24px;
      height: 24px;
      border-radius: 50%;
      background: #ffffff;
    }
    .type-pill-icon img {
      width: 16px;
      height: 16px;
    }
  `,
})
export class TypePillComponent {
  /** Nombre del tipo en inglés, como lo devuelve el backend (p. ej. 'fire'). */
  readonly type = input.required<string>();

  /** Color de fondo del chip; fallback gris para tipos desconocidos. */
  readonly color = computed(() => {
    const colors = POKEMON_TYPE_COLORS as Record<string, string>;
    return colors[this.type()] ?? '#919AA2';
  });

  /** Etiqueta en español; si el tipo no está mapeado, se muestra el nombre. */
  readonly label = computed(() => {
    const labels = POKEMON_TYPE_LABELS as Record<string, string>;
    return labels[this.type()] ?? this.type();
  });

  /** Color del texto según la luminancia del color del tipo. */
  readonly textColor = computed(() => typeTextColor(this.color()));

  /** URL del icono del tipo servido por el backend. */
  readonly icon = computed(() => typeIconUrl(this.type()));
}
