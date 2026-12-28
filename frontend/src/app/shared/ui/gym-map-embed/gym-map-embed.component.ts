import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';

import { buildOsmEmbedUrl } from '@shared/utils/osm';

/** Coordenadas de un punto del mapa (grados decimales). */
export interface GymMapCoordinates {
  latitude: number;
  longitude: number;
}

/**
 * Mapa embebido de OpenStreetMap centrado en un punto (change
 * add-public-raid-share-view): extraído de `RaidMapModalComponent` para que la
 * vista pública de una raid muestre el mapa en línea con el mismo iframe que el
 * modal. Usa `export/embed.html`, porque la página principal de OSM bloquea el
 * framing con su CSP.
 */
@Component({
  selector: 'app-gym-map-embed',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <iframe
      [src]="mapUrl()"
      width="100%"
      [height]="height()"
      loading="lazy"
      [title]="title()"
    ></iframe>
  `,
  styles: `
    :host {
      display: block;
    }
    iframe {
      border: 0;
      display: block;
    }
  `,
})
export class GymMapEmbedComponent {
  private readonly sanitizer = inject(DomSanitizer);

  /** Punto a centrar; el bbox (~500 m) define el zoom y `marker` lo sitúa. */
  readonly coordinates = input.required<GymMapCoordinates>();
  /** Texto accesible del iframe. */
  readonly title = input<string>('Mapa del gimnasio');
  /** Alto del iframe en píxeles. */
  readonly height = input<number>(320);

  /** URL del mapa ya sanitizada para el `src` del iframe. */
  readonly mapUrl = computed(() => {
    const { latitude, longitude } = this.coordinates();
    return this.sanitizer.bypassSecurityTrustResourceUrl(buildOsmEmbedUrl(latitude, longitude));
  });
}
