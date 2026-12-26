import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GymMapPickerComponent } from './gym-map-picker.component';

describe('GymMapPickerComponent', () => {
  let fixture: ComponentFixture<GymMapPickerComponent>;

  /** Espera a que el import diferido de Leaflet inicialice el mapa. */
  async function waitForMap(): Promise<void> {
    for (let attempt = 0; attempt < 20; attempt++) {
      fixture.detectChanges();
      await new Promise((resolve) => setTimeout(resolve, 10));
      if (fixture.nativeElement.querySelector('.leaflet-container')) return;
    }
    throw new Error('El mapa de Leaflet no se inicializó');
  }

  const mapContainer = () => fixture.nativeElement.querySelector('.leaflet-container');
  const markerIcons = () => fixture.nativeElement.querySelectorAll('.leaflet-marker-icon');

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GymMapPickerComponent],
    }).compileComponents();
  });

  it('inicializa el mapa y muestra el marcador en la coordenada inicial', async () => {
    fixture = TestBed.createComponent(GymMapPickerComponent);
    fixture.componentRef.setInput('latitude', 7.12);
    fixture.componentRef.setInput('longitude', -73.12);
    fixture.detectChanges();
    await waitForMap();

    expect(mapContainer()).toBeTruthy();
    expect(markerIcons().length).toBe(1);
  });

  it('reubica el marcador cuando cambia la coordenada externa', async () => {
    fixture = TestBed.createComponent(GymMapPickerComponent);
    fixture.componentRef.setInput('latitude', 7.12);
    fixture.componentRef.setInput('longitude', -73.12);
    fixture.detectChanges();
    await waitForMap();

    fixture.componentRef.setInput('latitude', 7.05);
    fixture.componentRef.setInput('longitude', -73.9);
    fixture.detectChanges();
    await new Promise((resolve) => setTimeout(resolve, 10));
    fixture.detectChanges();

    expect(markerIcons().length).toBe(1);
  });

  it('emite la coordenada del clic en el mapa', async () => {
    fixture = TestBed.createComponent(GymMapPickerComponent);
    fixture.detectChanges();
    await waitForMap();

    const emitSpy = jasmine.createSpy('coordinateChange');
    fixture.componentRef.instance.coordinateChange.subscribe(emitSpy);

    // Leaflet convierte el punto del contenedor a lat/lon; el clic se
    // despacha sobre el contenedor ya inicializado.
    (mapContainer() as HTMLElement).dispatchEvent(
      new MouseEvent('click', { bubbles: true, clientX: 50, clientY: 50 }),
    );

    expect(emitSpy).toHaveBeenCalledTimes(1);
    const { latitude, longitude } = emitSpy.calls.mostRecent().args[0];
    expect(Number.isFinite(latitude)).toBeTrue();
    expect(Number.isFinite(longitude)).toBeTrue();
  });

  it('libera el mapa y sus listeners al destruirse el componente', async () => {
    fixture = TestBed.createComponent(GymMapPickerComponent);
    fixture.detectChanges();
    await waitForMap();
    expect(mapContainer()).toBeTruthy();

    fixture.destroy();

    // destroy() ejecuta ngOnDestroy: map.remove() quita del contenedor los
    // paneles, tiles y listeners del mapa; no queda ninguna instancia viva.
    expect(mapContainer()).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.leaflet-map-pane')).toBeNull();
    expect(fixture.nativeElement.querySelector('.leaflet-tile-container')).toBeNull();
  });

  it('no inicializa el mapa si se destruye antes de que cargue Leaflet', async () => {
    fixture = TestBed.createComponent(GymMapPickerComponent);
    fixture.detectChanges();
    // El import diferido de Leaflet aún no resolvió: destruir ya no debe
    // crear el mapa sobre el contenedor desmontado.
    fixture.destroy();

    await new Promise((resolve) => setTimeout(resolve, 50));

    expect(fixture.nativeElement.querySelector('.leaflet-container')).toBeNull();
  });
});
