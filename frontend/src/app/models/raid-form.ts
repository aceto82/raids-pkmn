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
 * Datos del formulario de la raid usados para generar el texto formateado.
 */
export interface RaidFormData {
  bossId: number;
  bossName: string;
  bossShiny: boolean;
  bossOscuro: boolean;
  levelId: string;
  gymColor: GymColor;
  weather: string;
  round: number;
  mapUrl: boolean;
  time: string;
  confirmed: number;
}
