import { Injectable } from '@angular/core';

import type { Gym } from '@app/models/gym';
import type { Level } from '@app/models/level';
import type { RaidFormData } from '@app/models/raid-form';
import { GYM_COLOR_EMOJI, WEATHER_BOOST_ICONS } from '@app/models/raid-form';

/**
 * Genera el texto formateado de la raid listo para copiar y compartir.
 *
 * El texto se construye con funciones puras (sin dependencias) para facilitar la
 * cobertura unitaria. El orden de las líneas es fijo:
 *
 *   1. Título: *RAID POKEMON GO {CIUDAD})*
 *   2. Nivel
 *   3. Jefe (con sufijo " oscuro", "✨" e iconos de clima potenciado cuando aplique)
 *   4. Lugar (dirección)
 *   5. Gimnasio (nombre + emoji de color)
 *   6. Hora (formato 12h)
 *   7. Coordenadas
 *   8. Opcionales: ronda, mapa, confirmados
 *   9. Línea de confirmación
 */
@Injectable({ providedIn: 'root' })
export class FormatService {
  /**
   * Construye el texto completo de la raid.
   */
  buildFormat(data: RaidFormData, gym: Gym, level: Level): string {
    const lines: string[] = [];

    lines.push(`*RAID POKEMON GO ${gym.city.toUpperCase()}*`);
    lines.push(`Nivel: ${level.description}`);
    lines.push(this.buildBossLine(data));
    lines.push(`Lugar: ${gym.address}`);
    lines.push(`Gimnasio: ${gym.name} ${GYM_COLOR_EMOJI[data.gymColor]}`);
    lines.push(`Hora: ${formatTime12h(data.time)}`);
    lines.push(`Coordenadas: ${gym.coordinates.latitude}, ${gym.coordinates.longitude}`);

    if (data.round > 0) {
      lines.push(`Ronda: ${data.round}`);
    }
    if (data.mapUrl) {
      lines.push(`Mapa: ${buildMapUrl(gym)}`);
    }
    if (data.confirmed > 0) {
      lines.push(`Confirmados: ${data.confirmed}`);
    }

    lines.push('Confirma tu asistencia');

    return lines.join('\n');
  }

  /**
   * Línea del jefe de raid. Añade " oscuro", "✨" y, cuando el checkbox
   * "Clima potenciado" está activo, "⬆️" seguido de los iconos de clima
   * derivados de los tipos del jefe (máximo dos, deduplicados).
   */
  buildBossLine(data: RaidFormData): string {
    let line = `Jefe: ${data.bossName}`;
    if (data.bossDark) {
      line += ' oscuro';
    }
    if (data.bossShiny) {
      line += ' ✨';
    }
    if (data.weatherBoosted) {
      line += ` ⬆️${weatherBoostIcons(data.bossTypes)}`;
    }
    return line;
  }
}

/**
 * Convierte una hora en formato 24h ("HH:MM") a formato 12h con AM/PM.
 * Ej.: "21:30" -> "9:30 PM", "09:30" -> "9:30 AM".
 */
export function formatTime12h(time: string): string {
  const [hour, minute] = time.split(':').map(Number);
  const period = hour >= 12 ? 'PM' : 'AM';
  const hour12 = hour % 12 === 0 ? 12 : hour % 12;
  return `${hour12}:${String(minute).padStart(2, '0')} ${period}`;
}

/**
 * Iconos de clima potenciado de los tipos del jefe: un icono por tipo
 * (máximo dos), deduplicados cuando comparten clima. Los tipos desconocidos
 * se ignoran; si ninguno es reconocible se devuelve una cadena vacía.
 */
export function weatherBoostIcons(types: string[]): string {
  const icons: string[] = [];
  for (const type of types.slice(0, 2)) {
    const icon = (WEATHER_BOOST_ICONS as Record<string, string | undefined>)[type];
    if (icon && !icons.includes(icon)) {
      icons.push(icon);
    }
  }
  return icons.join('');
}

/**
 * Genera la URL de OpenStreetMap centrada en las coordenadas del gimnasio.
 */
export function buildMapUrl(gym: Gym): string {
  return `https://www.openstreetmap.org/?mlat=${gym.coordinates.latitude}&mllon=${gym.coordinates.longitude}`;
}

/**
 * Semilado del bbox (en grados, ~500 m) que define el zoom del mapa embebido.
 */
const OSM_EMBED_BBOX_DELTA = 0.005;

/**
 * Genera la URL del mapa de OpenStreetMap embebible en un iframe
 * (`export/embed.html`; la página principal bloquea el embedding vía CSP).
 * El bbox (~500 m) define el zoom y `marker` sitúa el punto de interés.
 */
export function buildOsmEmbedUrl(latitude: number, longitude: number): string {
  const west = longitude - OSM_EMBED_BBOX_DELTA;
  const south = latitude - OSM_EMBED_BBOX_DELTA;
  const east = longitude + OSM_EMBED_BBOX_DELTA;
  const north = latitude + OSM_EMBED_BBOX_DELTA;
  return (
    `https://www.openstreetmap.org/export/embed.html` +
    `?bbox=${west},${south},${east},${north}&layer=transportmap&marker=${latitude},${longitude}`
  );
}
