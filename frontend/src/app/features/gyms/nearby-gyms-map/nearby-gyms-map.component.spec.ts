import { ComponentFixture, TestBed } from '@angular/core/testing';

import type { GeoPosition } from '@core/geolocation/geolocation.service';
import type { Gym } from '@features/gyms/models/gym';
import { NearbyGymsMapComponent } from './nearby-gyms-map.component';

const userPosition: GeoPosition = { latitude: 7.06, longitude: -73.85 };

const gyms: Gym[] = [
  {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Bucaramanga',
    coordinates: { latitude: 7.12, longitude: -73.12 },
    status: 'ACTIVO',
  },
  {
    id: 'gym-2',
    name: 'Gimnasio Sur',
    address: 'Calle 15 # 20-30',
    city: 'Bucaramanga',
    coordinates: { latitude: 7.05, longitude: -73.9 },
    status: 'ACTIVO',
  },
];

describe('NearbyGymsMapComponent', () => {
  let fixture: ComponentFixture<NearbyGymsMapComponent>;

  /** Espera a que el import diferido de Leaflet inicialice el mapa. */
  async function waitForMap(): Promise<void> {
    for (let attempt = 0; attempt < 20; attempt++) {
      fixture.detectChanges();
      await new Promise((resolve) => setTimeout(resolve, 10));
      if (fixture.nativeElement.querySelector('.leaflet-container')) return;
    }
    throw new Error('El mapa de Leaflet no se inicializó');
  }

  async function create(user: GeoPosition | null, page: Gym[]): Promise<void> {
    fixture = TestBed.createComponent(NearbyGymsMapComponent);
    fixture.componentRef.setInput('userPosition', user);
    fixture.componentRef.setInput('gyms', page);
    fixture.detectChanges();
    await waitForMap();
    fixture.detectChanges();
  }

  const markerIcons = () => fixture.nativeElement.querySelectorAll('.leaflet-marker-icon');
  const circleMarkers = () => fixture.nativeElement.querySelectorAll('path.leaflet-interactive');

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NearbyGymsMapComponent],
    }).compileComponents();
  });

  it('dibuja un marcador por gimnasio y un marcador diferenciado para el usuario', async () => {
    await create(userPosition, gyms);

    expect(markerIcons().length).toBe(gyms.length);
    // El usuario es un circleMarker (path interactivo), no un pin de imagen.
    expect(circleMarkers().length).toBe(1);
  });

  it('muestra el nombre del gimnasio al hacer clic en su marcador', async () => {
    await create(userPosition, gyms);

    (markerIcons()[0] as HTMLElement).dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();

    const popup = fixture.nativeElement.querySelector('.leaflet-popup-content');
    expect(popup?.textContent).toContain('Gimnasio Norte');
  });

  it('los marcadores son enfocables con teclado y tienen nombre accesible', async () => {
    await create(userPosition, gyms);

    // Leaflet asigna tabIndex=0 y role=button al icono cuando `keyboard` está
    // activo (por defecto); title/alt aportan el nombre del gimnasio.
    const icon = markerIcons()[0] as HTMLElement;
    expect(icon.tabIndex).toBe(0);
    expect(icon.getAttribute('role')).toBe('button');
    expect(icon.getAttribute('title')).toBe('Gimnasio Norte');
    expect(icon.getAttribute('alt')).toBe('Gimnasio Norte');
  });

  it('reemplaza los marcadores al cambiar la página sin residuales', async () => {
    await create(userPosition, gyms);
    expect(markerIcons().length).toBe(2);

    fixture.componentRef.setInput('gyms', [gyms[0]]);
    fixture.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 10));
    fixture.detectChanges();

    expect(markerIcons().length).toBe(1);
  });

  it('sin gimnasios muestra únicamente la ubicación del usuario', async () => {
    await create(userPosition, []);

    expect(markerIcons().length).toBe(0);
    expect(circleMarkers().length).toBe(1);
  });

  it('no inicializa el mapa si se destruye antes de que cargue Leaflet', async () => {
    fixture = TestBed.createComponent(NearbyGymsMapComponent);
    fixture.componentRef.setInput('userPosition', userPosition);
    fixture.componentRef.setInput('gyms', gyms);
    fixture.detectChanges();
    // El import diferido de Leaflet aún no resolvió: destruir ya no debe
    // crear el mapa sobre el contenedor desmontado.
    fixture.destroy();

    await new Promise((resolve) => setTimeout(resolve, 50));

    expect(fixture.nativeElement.querySelector('.leaflet-container')).toBeNull();
  });
});
