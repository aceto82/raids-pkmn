import type { PokemonTypeName } from '@shared/utils/pokemon-type-colors';

/**
 * Colores de gimnasio de Pokémon GO y su emoji correspondiente.
 */
export type GymColor = 'yellow' | 'blue' | 'red' | 'white';

export const GYM_COLOR_EMOJI: Record<GymColor, string> = {
  yellow: '💛',
  blue: '💙',
  red: '❤',
  white: '🤍',
};

/**
 * Color de cada equipo para pintar el icono del gimnasio en la tarjeta de
 * raid. `white` usa un neutro visible (mismo fallback que
 * `POKEMON_TYPE_COLORS`), porque el blanco literal no se vería sobre
 * superficies claras.
 */
export const GYM_COLORS: Record<GymColor, string> = {
  yellow: '#FFCB05',
  blue: '#1E5AA8',
  red: '#E3350D',
  white: '#919AA2',
};

/**
 * Datos del formulario de la raid usados para generar el texto formateado.
 */
export interface RaidFormData {
  bossId: number;
  bossName: string;
  /** Tipos del jefe (claves en inglés); alimentan los iconos de clima del formato. */
  bossTypes: string[];
  bossShiny: boolean;
  bossDark: boolean;
  levelId: string;
  gymColor: GymColor;
  /** El jefe está potenciado por el clima (checkbox "Clima potenciado"). */
  weatherBoosted: boolean;
  round: number;
  mapUrl: boolean;
  time: string;
  confirmed: number;
}

/**
 * Icono del clima que potenciada cada tipo de Pokémon en Pokémon GO
 * (tabla de condiciones meteorológicas confirmada por el usuario, design D3).
 */
export const WEATHER_BOOST_ICONS: Readonly<Record<PokemonTypeName, string>> = {
  grass: '☀️',
  fire: '☀️',
  ground: '☀️',
  normal: '⛅',
  rock: '⛅',
  fairy: '☁️',
  fighting: '☁️',
  poison: '☁️',
  flying: '🌬️',
  dragon: '🌬️',
  psychic: '🌬️',
  water: '🌧️',
  electric: '🌧️',
  bug: '🌧️',
  dark: '🌫️',
  ghost: '🌫️',
  ice: '❄️',
  steel: '❄️',
};
