import { PAGE_SIZE, buildListParams } from './list-params';

describe('buildListParams', () => {
  it('construye page y size por defecto sin filtros', () => {
    const params = buildListParams({ page: 0, size: PAGE_SIZE });
    expect(params.get('page')).toBe('0');
    expect(params.get('size')).toBe('8');
    expect(params.has('city')).toBeFalsy();
    expect(params.has('search')).toBeFalsy();
    expect(params.has('lat')).toBeFalsy();
  });

  it('incluye la búsqueda cuando se proporciona', () => {
    const params = buildListParams({ page: 1, size: 20, search: 'pikachu' });
    expect(params.get('search')).toBe('pikachu');
    expect(params.get('page')).toBe('1');
  });

  it('incluye la ciudad cuando se proporciona sin cercanía', () => {
    const params = buildListParams({ page: 0, size: 8, city: 'Barrancabermeja' });
    expect(params.get('city')).toBe('Barrancabermeja');
  });

  it('incluye lat, lng y radiusKm cuando hay filtro de cercanía', () => {
    const params = buildListParams({
      page: 0,
      size: 8,
      nearby: { lat: 7.06, lng: -73.85, radiusKm: 40 },
    });
    expect(params.get('lat')).toBe('7.06');
    expect(params.get('lng')).toBe('-73.85');
    expect(params.get('radiusKm')).toBe('40');
  });

  it('omite la ciudad cuando el filtro de cercanía está activo', () => {
    const params = buildListParams({
      page: 2,
      size: 8,
      city: 'Barrancabermeja',
      nearby: { lat: 7.06, lng: -73.85, radiusKm: 25 },
    });
    expect(params.has('city')).toBeFalsy();
    expect(params.get('radiusKm')).toBe('25');
  });

  it('omite la búsqueda y la ciudad cuando no vienen', () => {
    const params = buildListParams({ page: 0, size: 8, search: undefined, city: undefined });
    expect(params.has('search')).toBeFalsy();
    expect(params.has('city')).toBeFalsy();
  });

  it('PAGE_SIZE es 8 (consistente entre componentes y servicios)', () => {
    expect(PAGE_SIZE).toBe(8);
  });
});
