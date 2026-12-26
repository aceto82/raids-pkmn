import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  effect,
  inject,
  input,
  OnDestroy,
  output,
  signal,
  viewChild,
  type ElementRef,
} from '@angular/core';
import { ChangeDetectorRef } from '@angular/core';
import type { Map as LeafletMap, Marker } from 'leaflet';

export interface GymCoordinate {
  latitude: number;
  longitude: number;
}

/**
 * Selector de ubicación con mapa interactivo de Leaflet y tiles de
 * OpenStreetMap (change gym-moderation-frontend, tarea 3.3).
 *
 * Clic en el mapa o arrastre del marcador fijan la coordenada; los cambios
 * externos en latitud/longitud reubican el marcador. La carga de Leaflet es
 * diferida (import dinámico) para no pesar en el bundle inicial.
 *
 * Al destruirse libera el mapa y sus listeners; si la destrucción ocurre antes
 * de que termine la carga diferida, no llega a inicializar el mapa.
 */
@Component({
  selector: 'app-gym-map-picker',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template:
    '<div #mapContainer class="gym-map-picker" role="application" aria-label="Mapa para elegir la ubicación"></div>',
  styleUrl: './gym-map-picker.component.scss',
})
export class GymMapPickerComponent implements OnDestroy {
  /** Coordenada actual del formulario (null si aún no se fijó). */
  readonly latitude = input<number | null>(null);
  readonly longitude = input<number | null>(null);
  /** Emite la coordenada elegida en el mapa. */
  readonly coordinateChange = output<GymCoordinate>();

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('mapContainer');
  private readonly cdr = inject(ChangeDetectorRef);
  private map: LeafletMap | null = null;
  private marker: Marker | null = null;
  private lastEmitted: GymCoordinate | null = null;
  private readonly ready = signal(false);
  private destroyed = false;

  /** Centro por defecto (Bucaramanga) cuando aún no hay coordenada. */
  private static readonly DEFAULT_CENTER: GymCoordinate = {
    latitude: 7.1193,
    longitude: -73.1198,
  };

  constructor() {
    afterNextRender(() => {
      void this.initMap();
    });

    effect(() => {
      const latitude = this.latitude();
      const longitude = this.longitude();
      if (!this.ready() || latitude == null || longitude == null) return;
      const position = { latitude, longitude };
      if (
        this.lastEmitted &&
        this.lastEmitted.latitude === latitude &&
        this.lastEmitted.longitude === longitude
      ) {
        return; // El cambio vino del propio mapa: no reaccionar.
      }
      this.moveMarker(position);
    });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.map?.remove();
    this.map = null;
    this.marker = null;
  }

  private async initMap(): Promise<void> {
    const leafletModule = await import('leaflet');
    // La carga diferida puede resolver con el componente ya destruido: no
    // inicializar el mapa sobre un contenedor desmontado.
    if (this.destroyed) return;
    const L = (leafletModule as { default?: typeof import('leaflet') }).default ?? leafletModule;
    const initial = this.currentCoordinate() ?? GymMapPickerComponent.DEFAULT_CENTER;
    this.map = L.map(this.container().nativeElement).setView(
      [initial.latitude, initial.longitude],
      15,
    );
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      // Atribución obligatoria de los datos ODbL de OpenStreetMap (el control
      // de atribución de Leaflet está activo por defecto y además añade su
      // propio crédito a Leaflet).
      attribution:
        '© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
    }).addTo(this.map);
    this.marker = L.marker([initial.latitude, initial.longitude], {
      draggable: true,
      icon: L.icon({
        iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
        shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
        iconSize: [25, 41],
        iconAnchor: [12, 41],
      }),
    }).addTo(this.map);
    this.map.on('click', (event: { latlng: { lat: number; lng: number } }) => {
      this.emit({ latitude: event.latlng.lat, longitude: event.latlng.lng });
    });
    this.marker.on('dragend', () => {
      const latlng = this.marker?.getLatLng();
      if (latlng) this.emit({ latitude: latlng.lat, longitude: latlng.lng });
    });
    this.ready.set(true);
    this.cdr.markForCheck();
  }

  private currentCoordinate(): GymCoordinate | null {
    const latitude = this.latitude();
    const longitude = this.longitude();
    return latitude != null && longitude != null ? { latitude, longitude } : null;
  }

  private moveMarker(position: GymCoordinate): void {
    this.marker?.setLatLng([position.latitude, position.longitude]);
    this.map?.setView([position.latitude, position.longitude]);
  }

  private emit(position: GymCoordinate): void {
    this.lastEmitted = position;
    this.moveMarker(position);
    this.coordinateChange.emit(position);
  }
}
