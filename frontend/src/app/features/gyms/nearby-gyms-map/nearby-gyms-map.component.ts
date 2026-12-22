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
 */
@Component({
  selector: 'app-nearby-gyms-map',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template:
    '<div #mapContainer class="nearby-gyms-map" role="application" aria-label="Mapa de gimnasios cercanos"></div>',
  styleUrl: './nearby-gyms-map.component.scss',
})
export class NearbyGymsMapComponent implements OnDestroy {
  /** Ubicación del usuario (null hasta que el filtro de cercanía obtenga la posición). */
  readonly userPosition = input<GeoPosition | null>(null);
  /** Gimnasios de la página actual a marcar en el mapa. */
  readonly gyms = input<readonly Gym[]>([]);

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private leaflet: typeof import('leaflet') | null = null;
  private map: LeafletMap | null = null;
  private markersLayer: LayerGroup | null = null;
  private readonly ready = signal(false);

  /** Centro por defecto (Bucaramanga) cuando aún no hay ni usuario ni gimnasios. */
  private static readonly DEFAULT_CENTER: GeoPosition = {
    latitude: 7.1193,
    longitude: -73.1198,
  };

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
    this.map?.remove();
    this.map = null;
    this.markersLayer = null;
    this.leaflet = null;
  }

  private async initMap(): Promise<void> {
    const leafletModule = await import('leaflet');
    const L = (leafletModule as { default?: typeof import('leaflet') }).default ?? leafletModule;
    this.leaflet = L;
    const initial = this.initialCenter();
    this.map = L.map(this.container().nativeElement).setView(
      [initial.latitude, initial.longitude],
      NearbyGymsMapComponent.SINGLE_POINT_ZOOM,
    );
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      // Atribución obligatoria de los datos ODbL de OpenStreetMap.
      attribution:
        '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(this.map);
    this.markersLayer = L.layerGroup().addTo(this.map);
    this.ready.set(true);
    // El contenedor puede aparecer con tamaño 0 antes del primer layout.
    this.map.invalidateSize();
  }

  private initialCenter(): GeoPosition {
    return (
      this.userPosition() ?? this.gyms()[0]?.coordinates ?? NearbyGymsMapComponent.DEFAULT_CENTER
    );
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
        icon: L.icon({
          iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
          shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
          iconSize: [25, 41],
          iconAnchor: [12, 41],
        }),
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
