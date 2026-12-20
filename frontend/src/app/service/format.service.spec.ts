import {
  FormatService,
  formatTime12h,
  buildMapUrl,
  buildOsmEmbedUrl,
  weatherBoostIcons,
} from './format.service';
import type { Gym } from '@app/models/gym';
import type { Level } from '@app/models/level';
import type { RaidFormData } from '@app/models/raid-form';

describe('FormatService', () => {
  let service: FormatService;

  const gym: Gym = {
    id: 'c6a9f5fa-86cd-56b4-948b-0daa8e106eee',
    name: 'Gimnasio Central',
    address: 'Calle Mayor 10',
    city: 'Barranca Bermeja',
    coordinates: { latitude: 40.4153, longitude: -3.6845 },
  };

  const level: Level = {
    id: '3996a99c-2151-50b0-b8a6-108de0bd3c61',
    description: 'Máxima',
    icon: '🥇',
    status: 'A',
  };

  const baseData: RaidFormData = {
    bossId: 1,
    bossName: 'Charizard',
    bossTypes: [],
    bossShiny: false,
    bossDark: false,
    levelId: '3996a99c-2151-50b0-b8a6-108de0bd3c61',
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 0,
    mapUrl: false,
    time: '21:30',
    confirmed: 0,
  };

  beforeEach(() => {
    service = new FormatService();
  });

  describe('buildFormat', () => {
    it('genera el texto completo con todas las secciones opcionales', () => {
      const data: RaidFormData = {
        ...baseData,
        round: 2,
        mapUrl: true,
        confirmed: 3,
      };

      const text = service.buildFormat(data, gym, level);

      expect(text).toBe(
        [
          '*RAID POKEMON GO BARRANCA BERMEJA*',
          'Nivel: Máxima',
          'Jefe: Charizard',
          'Lugar: Calle Mayor 10',
          'Gimnasio: Gimnasio Central 💛',
          'Hora: 9:30 PM',
          'Coordenadas: 40.4153, -3.6845',
          'Ronda: 2',
          `Mapa: ${buildMapUrl(gym)}`,
          'Confirmados: 3',
          'Confirma tu asistencia',
        ].join('\n'),
      );
    });

    it('no incluye ninguna línea Clima aunque el clima esté potenciado', () => {
      const text = service.buildFormat(
        { ...baseData, weatherBoosted: true, bossTypes: ['fire'] },
        gym,
        level,
      );

      expect(text).not.toContain('Clima:');
      expect(text).toContain('Jefe: Charizard ⬆️☀️');
    });

    it('omite las secciones opcionales cuando no están activas', () => {
      const text = service.buildFormat(baseData, gym, level);

      expect(text).toContain('Coordenadas: 40.4153, -3.6845');
      expect(text).toContain('Confirma tu asistencia');
      expect(text).not.toContain('Clima:');
      expect(text).not.toContain('Ronda:');
      expect(text).not.toContain('Mapa:');
      expect(text).not.toContain('Confirmados:');
    });

    it('incluye el sufijo " oscuro" cuando el jefe es oscuro', () => {
      const text = service.buildFormat({ ...baseData, bossDark: true }, gym, level);

      expect(text).toContain('Jefe: Charizard oscuro');
    });

    it('incluye "✨" cuando el jefe es shiny', () => {
      const text = service.buildFormat({ ...baseData, bossShiny: true }, gym, level);

      expect(text).toContain('Jefe: Charizard ✨');
    });

    it('combinan oscuro y shiny', () => {
      const text = service.buildFormat(
        { ...baseData, bossDark: true, bossShiny: true },
        gym,
        level,
      );

      expect(text).toContain('Jefe: Charizard oscuro ✨');
    });

    it('añade el icono de clima de un único tipo', () => {
      const text = service.buildFormat(
        { ...baseData, weatherBoosted: true, bossTypes: ['fire'] },
        gym,
        level,
      );

      expect(text).toContain('Jefe: Charizard ⬆️☀️');
    });

    it('añade un icono por tipo cuando los climas son distintos', () => {
      const text = service.buildFormat(
        { ...baseData, weatherBoosted: true, bossTypes: ['water', 'psychic'] },
        gym,
        level,
      );

      expect(text).toContain('Jefe: Charizard ⬆️🌧️🌬️');
    });

    it('deduplica el icono cuando los dos tipos comparten clima', () => {
      const text = service.buildFormat(
        { ...baseData, weatherBoosted: true, bossTypes: ['fire', 'grass'] },
        gym,
        level,
      );

      expect(text).toContain('Jefe: Charizard ⬆️☀️');
      expect(text).not.toContain('☀️☀️');
    });

    it('no añade símbolos de clima cuando el checkbox está inactivo', () => {
      const text = service.buildFormat({ ...baseData, bossTypes: ['fire'] }, gym, level);

      expect(text).toContain('Jefe: Charizard');
      expect(text).not.toContain('⬆️');
    });

    it('combina oscuro, shiny y clima en el orden correcto', () => {
      const text = service.buildFormat(
        {
          ...baseData,
          bossDark: true,
          bossShiny: true,
          weatherBoosted: true,
          bossTypes: ['ice'],
        },
        gym,
        level,
      );

      expect(text).toContain('Jefe: Charizard oscuro ✨ ⬆️❄️');
    });

    it('usa el emoji correcto según el color del gimnasio', () => {
      expect(service.buildFormat({ ...baseData, gymColor: 'blue' }, gym, level)).toContain(
        'Gimnasio: Gimnasio Central 💙',
      );
      expect(service.buildFormat({ ...baseData, gymColor: 'red' }, gym, level)).toContain(
        'Gimnasio: Gimnasio Central ❤',
      );
      expect(service.buildFormat({ ...baseData, gymColor: 'white' }, gym, level)).toContain(
        'Gimnasio: Gimnasio Central 🤍',
      );
    });
  });

  describe('formatTime12h', () => {
    it('convierte hora 24h a 12h PM', () => {
      expect(formatTime12h('21:30')).toBe('9:30 PM');
    });

    it('convierte hora 24h a 12h AM', () => {
      expect(formatTime12h('09:30')).toBe('9:30 AM');
    });

    it('maneja medianoche (00:xx -> 12:xx AM)', () => {
      expect(formatTime12h('00:15')).toBe('12:15 AM');
    });

    it('maneja mediodía (12:xx -> 12:xx PM)', () => {
      expect(formatTime12h('12:00')).toBe('12:00 PM');
    });
  });

  describe('weatherBoostIcons', () => {
    it('mapea un tipo a su icono de clima', () => {
      expect(weatherBoostIcons(['electric'])).toBe('🌧️');
      expect(weatherBoostIcons(['fairy'])).toBe('☁️');
      expect(weatherBoostIcons(['dark'])).toBe('🌫️');
    });

    it('devuelve un icono por tipo, deduplicados', () => {
      expect(weatherBoostIcons(['water', 'psychic'])).toBe('🌧️🌬️');
      expect(weatherBoostIcons(['fire', 'grass'])).toBe('☀️');
    });

    it('ignora tipos desconocidos y vacío', () => {
      expect(weatherBoostIcons(['desconocido'])).toBe('');
      expect(weatherBoostIcons([])).toBe('');
    });
  });

  describe('buildMapUrl', () => {
    it('genera la URL de OpenStreetMap con las coordenadas', () => {
      expect(buildMapUrl(gym)).toBe('https://www.openstreetmap.org/?mlat=40.4153&mllon=-3.6845');
    });
  });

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
});
