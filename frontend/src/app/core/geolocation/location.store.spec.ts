import { TestBed } from '@angular/core/testing';

import { GeolocationService, type GeoPosition } from './geolocation.service';
import { DEFAULT_RADIUS_KM, LocationStore } from './location.store';

/** Falso servicio de geolocalización configurable por test. */
class GeolocationServiceStub extends GeolocationService {
  supported = true;
  position: GeoPosition = { latitude: 7.06, longitude: -73.85 };
  error: unknown = null;

  override isSupported(): boolean {
    return this.supported;
  }

  override getCurrentPosition(): Promise<GeoPosition> {
    return this.error === null ? Promise.resolve(this.position) : Promise.reject(this.error);
  }
}

describe('LocationStore', () => {
  let store: InstanceType<typeof LocationStore>;
  let geolocation: GeolocationServiceStub;

  beforeEach(() => {
    geolocation = new GeolocationServiceStub();
    TestBed.configureTestingModule({
      providers: [{ provide: GeolocationService, useValue: geolocation }],
    });
    store = TestBed.inject(LocationStore);
  });

  it('arranca inactivo, sin posición, con radio 40 km y permiso idle', () => {
    expect(store.enabled()).toBeFalse();
    expect(store.position()).toBeNull();
    expect(store.radiusKm()).toBe(DEFAULT_RADIUS_KM);
    expect(store.radiusKm()).toBe(40);
    expect(store.permission()).toBe('idle');
  });

  it('available es verdadero cuando el servicio soporta geolocalización', () => {
    expect(store.available()).toBeTrue();
  });

  it('available es falso cuando el servicio no soporta geolocalización', () => {
    // `available` es computed sobre un valor no señal: se evalúa una sola vez,
    // así que el soporte falso se configura antes de la primera lectura.
    geolocation.supported = false;
    expect(store.available()).toBeFalse();
  });

  it('activate con permiso concedido guarda la posición y activa el filtro', async () => {
    const activated = await store.activate();

    expect(activated).toBeTrue();
    expect(store.enabled()).toBeTrue();
    expect(store.permission()).toBe('granted');
    expect(store.position()).toEqual({ latitude: 7.06, longitude: -73.85 });
  });

  it('activate con permiso denegado marca denied y no activa el filtro', async () => {
    geolocation.error = { code: 1 };

    const activated = await store.activate();

    expect(activated).toBeFalse();
    expect(store.enabled()).toBeFalse();
    expect(store.permission()).toBe('denied');
    expect(store.position()).toBeNull();
  });

  it('activate sin soporte marca unavailable y no intenta obtener la posición', async () => {
    geolocation.supported = false;
    const getPosition = spyOn(geolocation, 'getCurrentPosition').and.callThrough();

    const activated = await store.activate();

    expect(activated).toBeFalse();
    expect(store.permission()).toBe('unavailable');
    expect(getPosition).not.toHaveBeenCalled();
  });

  it('deactivate desactiva el filtro conservando la posición obtenida', async () => {
    await store.activate();

    store.deactivate();

    expect(store.enabled()).toBeFalse();
    expect(store.position()).toEqual({ latitude: 7.06, longitude: -73.85 });
    expect(store.permission()).toBe('granted');
  });

  it('setRadius cambia el radio activo', () => {
    store.setRadius(10);
    expect(store.radiusKm()).toBe(10);
  });
});
