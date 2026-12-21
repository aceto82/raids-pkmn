import { buildOsmEmbedUrl } from './osm';

describe('buildOsmEmbedUrl', () => {
  it('genera la URL embebible con bbox ~500 m y marcador', () => {
    expect(buildOsmEmbedUrl(40.4153, -3.6845)).toBe(
      'https://www.openstreetmap.org/export/embed.html?bbox=-3.6895,40.4103,-3.6795,' +
        '40.420300000000005&layer=transportmap&marker=40.4153,-3.6845',
    );
  });

  it('centra el bbox en las coordenadas indicadas', () => {
    const url = buildOsmEmbedUrl(40.4153, -3.6845);
    const bbox = url
      .match(/bbox=([^&]+)/)![1]
      .split(',')
      .map(Number);
    const [west, south, east, north] = bbox;
    expect((west + east) / 2).toBeCloseTo(-3.6845, 6);
    expect((south + north) / 2).toBeCloseTo(40.4153, 6);
    expect(east - west).toBeCloseTo(0.01, 6);
    expect(north - south).toBeCloseTo(0.01, 6);
  });
});
