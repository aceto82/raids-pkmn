import { TestBed } from '@angular/core/testing';

import { GeolocationService } from './geolocation.service';

describe('GeolocationService', () => {
  let service: GeolocationService;
  let getCurrentPosition: jasmine.Spy;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(GeolocationService);
    getCurrentPosition = spyOn(navigator.geolocation, 'getCurrentPosition');
  });

  it('isSupported es verdadero con la API presente en contexto seguro', () => {
    expect(service.isSupported()).toBeTrue();
  });

  it('getCurrentPosition resuelve con la posición del navegador', async () => {
    getCurrentPosition.and.callFake((success: PositionCallback) =>
      success({ coords: { latitude: 7.06, longitude: -73.85 } } as GeolocationPosition),
    );

    const position = await service.getCurrentPosition();

    expect(position).toEqual({ latitude: 7.06, longitude: -73.85 });
    expect(getCurrentPosition).toHaveBeenCalledOnceWith(
      jasmine.any(Function),
      jasmine.any(Function),
      GeolocationService.POSITION_OPTIONS,
    );
  });

  it('getCurrentPosition rechaza con el error del navegador (permiso denegado)', async () => {
    const denied = { code: 1 } as GeolocationPositionError;
    getCurrentPosition.and.callFake((_success: PositionCallback, error: PositionErrorCallback) =>
      error(denied),
    );

    await expectAsync(service.getCurrentPosition()).toBeRejected();
  });

  it('isSupported es falso cuando falta la API de geolocalización', () => {
    Object.defineProperty(navigator, 'geolocation', { value: undefined, configurable: true });
    try {
      expect(service.isSupported()).toBeFalse();
    } finally {
      delete (navigator as { geolocation?: Geolocation }).geolocation;
    }
  });

  it('getCurrentPosition rechaza sin intentar obtenerla cuando no hay soporte', async () => {
    spyOn(service, 'isSupported').and.returnValue(false);

    await expectAsync(service.getCurrentPosition()).toBeRejected();
    expect(getCurrentPosition).not.toHaveBeenCalled();
  });
});
