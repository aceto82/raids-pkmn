import { TestBed } from '@angular/core/testing';

import { GeocodingService } from './geocoding.service';

describe('GeocodingService', () => {
  let service: GeocodingService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(GeocodingService);
  });

  function stubFetch(body: unknown) {
    spyOn(globalThis, 'fetch').and.returnValue(
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(body),
      } as Response),
    );
  }

  it('construye dirección y ciudad desde la respuesta de Nominatim', async () => {
    stubFetch({
      address: { road: 'Calle 10', house_number: '45', suburb: 'Centro', city: 'Bucaramanga' },
    });
    expect(await service.reverseGeocode(7.1193, -73.1198)).toEqual({
      address: 'Calle 10 45, Centro',
      city: 'Bucaramanga',
    });
  });

  it('usa town como ciudad cuando no hay city', async () => {
    stubFetch({ address: { road: 'Cra 1', town: 'Floridablanca' } });
    expect(await service.reverseGeocode(7.1, -73.1)).toEqual({
      address: 'Cra 1',
      city: 'Floridablanca',
    });
  });

  it('resuelve null cuando no hay dirección', async () => {
    stubFetch({});
    expect(await service.reverseGeocode(0, 0)).toBeNull();
  });

  it('resuelve null ante error de red', async () => {
    spyOn(globalThis, 'fetch').and.returnValue(Promise.reject(new Error('red')));
    expect(await service.reverseGeocode(0, 0)).toBeNull();
  });
});
