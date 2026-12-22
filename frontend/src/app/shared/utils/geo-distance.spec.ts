import { formatDistanceKm, haversineKm } from './geo-distance';

describe('haversineKm', () => {
  it('la misma distancia es cero', () => {
    expect(haversineKm(7.06396, -73.83995, 7.06396, -73.83995)).toBe(0);
  });

  it('un grado de longitud en el ecuador mide ~111 km', () => {
    expect(haversineKm(0, 0, 0, 1)).toBeCloseTo(111.19, 0);
  });

  it('un par conocido de gimnasios sembrados mide ~1,8 km', () => {
    // "A M D I S" (7.06396, -73.83995) y "Armadillos" (7.06111, -73.85597).
    expect(haversineKm(7.06396, -73.83995, 7.06111, -73.85597)).toBeCloseTo(1.8, 1);
  });

  it('la distancia es simétrica', () => {
    const a = haversineKm(7.06396, -73.83995, 4.60971, -74.08175);
    const b = haversineKm(4.60971, -74.08175, 7.06396, -73.83995);
    expect(a).toBe(b);
  });

  it('dos puntos antipodales son media circunferencia', () => {
    expect(haversineKm(0, 0, 0, 180)).toBeCloseTo(Math.PI * 6371, 0);
  });
});

describe('formatDistanceKm', () => {
  it('formatea con 1 decimal y separador decimal local', () => {
    expect(formatDistanceKm(3.24)).toBe('3,2 km');
    expect(formatDistanceKm(0.04)).toBe('0,0 km');
    expect(formatDistanceKm(55)).toBe('55,0 km');
  });
});
