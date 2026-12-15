import { FormatService, formatTime12h, buildMapUrl } from './format.service';
import { Gym } from '../models/gym';
import { Nivel } from '../models/nivel';
import { RaidFormData } from '../models/raid-form';

describe('FormatService', () => {
  let service: FormatService;

  const gym: Gym = {
    id: 'c6a9f5fa-86cd-56b4-948b-0daa8e106eee',
    name: 'Gimnasio Central',
    address: 'Calle Mayor 10',
    city: 'Barranca Bermeja',
    coordinates: { latitude: 40.4153, longitude: -3.6845 },
  };

  const nivel: Nivel = {
    id: '3996a99c-2151-50b0-b8a6-108de0bd3c61',
    descripcion: 'Máxima',
    icono: '🥇',
    estado: 'A',
  };

  const baseData: RaidFormData = {
    bossId: 1,
    bossName: 'Charizard',
    bossShiny: false,
    bossOscuro: false,
    levelId: '3996a99c-2151-50b0-b8a6-108de0bd3c61',
    gymColor: 'yellow',
    weather: '',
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
        weather: 'Soleado',
        round: 2,
        mapUrl: true,
        confirmed: 3,
      };

      const text = service.buildFormat(data, gym, nivel);

      expect(text).toBe(
        [
          '*RAID POKEMON GO BARRANCA BERMEJA*',
          'Nivel: Máxima',
          'Jefe: Charizard',
          'Lugar: Calle Mayor 10',
          'Gimnasio: Gimnasio Central 💛',
          'Hora: 9:30 PM',
          'Coordenadas: 40.4153, -3.6845',
          'Clima: Soleado',
          'Ronda: 2',
          `Mapa: ${buildMapUrl(gym)}`,
          'Confirmados: 3',
          'Confirma tu asistencia',
        ].join('\n'),
      );
    });

    it('omite las secciones opcionales cuando no están activas', () => {
      const text = service.buildFormat(baseData, gym, nivel);

      expect(text).toContain('Coordenadas: 40.4153, -3.6845');
      expect(text).toContain('Confirma tu asistencia');
      expect(text).not.toContain('Clima:');
      expect(text).not.toContain('Ronda:');
      expect(text).not.toContain('Mapa:');
      expect(text).not.toContain('Confirmados:');
    });

    it('incluye el sufijo " oscuro" cuando el jefe es oscuro', () => {
      const text = service.buildFormat({ ...baseData, bossOscuro: true }, gym, nivel);

      expect(text).toContain('Jefe: Charizard oscuro');
    });

    it('incluye "✨" cuando el jefe es shiny', () => {
      const text = service.buildFormat({ ...baseData, bossShiny: true }, gym, nivel);

      expect(text).toContain('Jefe: Charizard ✨');
    });

    it('combinan oscuro y shiny', () => {
      const text = service.buildFormat({ ...baseData, bossOscuro: true, bossShiny: true }, gym, nivel);

      expect(text).toContain('Jefe: Charizard oscuro ✨');
    });

    it('usa el emoji correcto según el color del gimnasio', () => {
      expect(service.buildFormat({ ...baseData, gymColor: 'blue' }, gym, nivel)).toContain('Gimnasio: Gimnasio Central 💙');
      expect(service.buildFormat({ ...baseData, gymColor: 'red' }, gym, nivel)).toContain('Gimnasio: Gimnasio Central ❤');
      expect(service.buildFormat({ ...baseData, gymColor: 'white' }, gym, nivel)).toContain('Gimnasio: Gimnasio Central 🤍');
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

  describe('buildMapUrl', () => {
    it('genera la URL de OpenStreetMap con las coordenadas', () => {
      expect(buildMapUrl(gym)).toBe(
        'https://www.openstreetmap.org/?mlat=40.4153&mllon=-3.6845',
      );
    });
  });
});
