import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  effect,
  input,
  OnDestroy,
  signal,
  viewChild,
  type ElementRef,
} from '@angular/core';
import type { LayerGroup, Map as LeafletMap } from 'leaflet';

import type { LeafletModule } from '@shared/utils/leaflet';
import { createLeafletMap, DEFAULT_CENTER, defaultIcon } from '@shared/utils/leaflet';
import type { GeoPosition } from '@core/geolocation/geolocation.service';
import type { Gym } from '@features/gyms/models/gym';

/**
 * Mapa de solo lectura con la ubicación del usuario y los gimnasios de la
 * página actual (change add-nearby-gyms-map).
 *
 * La ubicación del usuario se dibuja como un `circleMarker` diferenciado y
 * cada gimnasio con el pin estándar; al hacer clic en un marcador de gimnasio
 * se muestra su nombre en un popup. La vista se enmarca con `fitBounds`
 * sobre usuario + gimnasios. La carga de Leaflet es diferida (import
 * dinámico) para no pesar en el bundle inicial, como en el picker del
 * formulario.
 *
 * Accesibilidad (change frontend-accessibility-fixes): el contenedor se
 * anuncia como `region` (no `application`); los marcadores de gimnasio son
 * enfocables con Tab y se activan con Enter/Espacio gracias al `keyboard`
 * por defecto de Leaflet (`tabIndex=0` + `role=button` en el icono), y su
 * `title`/`alt` dan nombre accesible al icono.
 */
@Component({
  selector: 'app-nearby-gyms-map',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template:
    '<div #mapContainer class="nearby-gyms-map" role="region" aria-label="Mapa de gimnasios cercanos"></div>',
  styleUrl: './nearby-gyms-map.component.scss',
})
export class NearbyGymsMapComponent implements OnDestroy {
  /** Ubicación del usuario (null hasta que el filtro de cercanía obtenga la posición). */
  readonly userPosition = input<GeoPosition | null>(null);
  /** Gimnasios de la página actual a marcar en el mapa. */
  readonly gyms = input<readonly Gym[]>([]);

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private leaflet: LeafletModule | null = null;
  private map: LeafletMap | null = null;
  private markersLayer: LayerGroup | null = null;
  private readonly ready = signal(false);
  private destroyed = false;

  /** Zoom cuando solo hay un punto que mostrar. */
  private static readonly SINGLE_POINT_ZOOM = 15;

  constructor() {
    afterNextRender(() => {
      void this.initMap();
    });

    effect(() => {
      // La sincronización depende de la preparación del mapa: hasta que
      // `ready` sea true no hay Leaflet ni contenedor inicializado.
      if (!this.ready()) return;
      this.syncMarkers();
    });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.map?.remove();
    this.map = null;
    this.markersLayer = null;
    this.leaflet = null;
  }

  private async initMap(): Promise<void> {
    const initial = this.initialCenter();
    const created = await createLeafletMap(
      this.container().nativeElement,
      initial,
      NearbyGymsMapComponent.SINGLE_POINT_ZOOM,
      () => this.destroyed,
    );
    // La carga diferida puede resolver con el componente ya destruido: no
    // inicializar el mapa sobre un contenedor desmontado.
    if (!created) return;
    const { L, map } = created;
    this.leaflet = L;
    this.map = map;
    this.markersLayer = L.layerGroup().addTo(this.map);
    this.ready.set(true);
    // El contenedor puede aparecer con tamaño 0 antes del primer layout.
    this.map.invalidateSize();
  }

  private initialCenter(): GeoPosition {
    return this.userPosition() ?? this.gyms()[0]?.coordinates ?? DEFAULT_CENTER;
  }

  private syncMarkers(): void {
    const L = this.leaflet;
    if (!L || !this.map || !this.markersLayer) return;
    this.markersLayer.clearLayers();
    const points: [number, number][] = [];

    const user = this.userPosition();
    if (user) {
      L.circleMarker([user.latitude, user.longitude], {
        radius: 9,
        color: '#ffffff',
        weight: 3,
        fillColor: '#2563eb',
        fillOpacity: 1,
      }).addTo(this.markersLayer);
      points.push([user.latitude, user.longitude]);
    }

    for (const gym of this.gyms()) {
      L.marker([gym.coordinates.latitude, gym.coordinates.longitude], {
        icon: defaultIcon(L),
        // Nombre accesible del icono para asistencias técnicas (el foco y la
        // activación con Enter/Espacio los da el `keyboard` por defecto de
        // Leaflet; ver JSDoc de la clase).
        title: gym.name,
        alt: gym.name,
      })
        .bindPopup(gym.name)
        .addTo(this.markersLayer);
      points.push([gym.coordinates.latitude, gym.coordinates.longitude]);
    }

    if (points.length === 1) {
      this.map.setView(points[0], NearbyGymsMapComponent.SINGLE_POINT_ZOOM);
    } else if (points.length > 1) {
      this.map.fitBounds(L.latLngBounds(points), { padding: [40, 40] });
    }
  }
}
