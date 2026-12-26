import { Mock } from 'vitest';
import { TestBed } from '@angular/core/testing';

import { GeolocationService } from './geolocation.service';

describe('GeolocationService', () => {
  let service: GeolocationService;
  let getCurrentPosition: Mock;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    // jsdom no trae la API de geolocalización: se stubbeea antes de spiar.
    if (!navigator.geolocation) {
      Object.defineProperty(navigator, 'geolocation', {
        value: { getCurrentPosition: () => undefined },
        configurable: true,
      });
    }
    // jsdom corre con contextos no seguros: el servicio exige contexto seguro.
    Object.defineProperty(window, 'isSecureContext', {
      value: true,
      configurable: true,
    });
    service = TestBed.inject(GeolocationService);
    getCurrentPosition = vi.spyOn(navigator.geolocation, 'getCurrentPosition');
  });

  it('isSupported es verdadero con la API presente en contexto seguro', () => {
    expect(service.isSupported()).toBeTruthy();
  });

  it('getCurrentPosition resuelve con la posición del navegador', async () => {
    getCurrentPosition.mockImplementation((success: PositionCallback) =>
      success({ coords: { latitude: 7.06, longitude: -73.85 } } as GeolocationPosition),
    );

    const position = await service.getCurrentPosition();

    expect(position).toEqual({ latitude: 7.06, longitude: -73.85 });
    expect(getCurrentPosition).toHaveBeenCalledTimes(1);
    expect(getCurrentPosition).toHaveBeenCalledWith(
      expect.any(Function),
      expect.any(Function),
      GeolocationService.POSITION_OPTIONS,
    );
  });

  it('getCurrentPosition rechaza con el error del navegador (permiso denegado)', async () => {
    const denied = { code: 1 } as GeolocationPositionError;
    getCurrentPosition.mockImplementation(
      (_success: PositionCallback, error: PositionErrorCallback) => error(denied),
    );

    await expect(service.getCurrentPosition()).rejects.toThrow();
  });

  it('isSupported es falso cuando falta la API de geolocalización', () => {
    Object.defineProperty(navigator, 'geolocation', { value: undefined, configurable: true });
    try {
      expect(service.isSupported()).toBeFalsy();
    } finally {
      delete (navigator as { geolocation?: Geolocation }).geolocation;
    }
  });

  it('getCurrentPosition rechaza sin intentar obtenerla cuando no hay soporte', async () => {
    vi.spyOn(service, 'isSupported').mockReturnValue(false);

    await expect(service.getCurrentPosition()).rejects.toThrow();
    expect(getCurrentPosition).not.toHaveBeenCalled();
  });
});
