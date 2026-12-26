/**
 * Nombres de los 18 tipos de Pokémon, en el orden de los iconos de la lámina
 * `tipos.svg` (diseño de Figma, nodo 1203-27365).
 */
export type PokemonTypeName =
  | 'water'
  | 'dragon'
  | 'electric'
  | 'fairy'
  | 'ghost'
  | 'fire'
  | 'ice'
  | 'grass'
  | 'bug'
  | 'fighting'
  | 'normal'
  | 'dark'
  | 'steel'
  | 'rock'
  | 'psychic'
  | 'ground'
  | 'poison'
  | 'flying';

/**
 * Color de cada tipo, tomado del fill de su icono (`assets/type-icons/<tipo>.svg`).
 */
export const POKEMON_TYPE_COLORS: Readonly<Record<PokemonTypeName, string>> = {
  water: '#5090D6',
  dragon: '#0B6DC3',
  electric: '#F4D23C',
  fairy: '#EC8FE6',
  ghost: '#5269AD',
  fire: '#FF9D55',
  ice: '#73CEC0',
  grass: '#63BC5A',
  bug: '#91C12F',
  fighting: '#CE416B',
  normal: '#919AA2',
  dark: '#5A5465',
  steel: '#5A8EA2',
  rock: '#C5B78C',
  psychic: '#FA7179',
  ground: '#D97845',
  poison: '#B567CE',
  flying: '#89AAE3',
};

/**
 * Etiquetas en español (latinoamericano, como el diseño de Figma) de cada tipo.
 */
export const POKEMON_TYPE_LABELS: Readonly<Record<PokemonTypeName, string>> = {
  water: 'Agua',
  dragon: 'Dragón',
  electric: 'Eléctrico',
  fairy: 'Hada',
  ghost: 'Fantasma',
  fire: 'Fuego',
  ice: 'Hielo',
  grass: 'Hierba',
  bug: 'Bicho',
  fighting: 'Lucha',
  normal: 'Normal',
  dark: 'Siniestro',
  steel: 'Acero',
  rock: 'Roca',
  psychic: 'Psíquico',
  ground: 'Tierra',
  poison: 'Veneno',
  flying: 'Volador',
};

/**
 * Color del tipo para consumidores que reciben `string` del backend (p. ej.
 * `Raid.bossTypes`, `Pokemon.types`): un único sitio hace la conversión del
 * mapa tipado a búsqueda por string. Los tipos desconocidos caen en el color
 * de `normal`.
 */
export function pokemonTypeColor(type: string): string {
  return (
    (POKEMON_TYPE_COLORS as Readonly<Record<string, string>>)[type] ?? POKEMON_TYPE_COLORS.normal
  );
}

/**
 * Etiqueta en español del tipo para consumidores que reciben `string` del
 * backend. Si el tipo no está mapeado, se muestra el nombre recibido.
 */
export function pokemonTypeLabel(type: string): string {
  return (POKEMON_TYPE_LABELS as Readonly<Record<string, string>>)[type] ?? type;
}

/**
 * URL del icono SVG de un tipo (servido desde `assets/type-icons/`).
 */
export function typeIconUrl(type: string): string {
  return `assets/type-icons/${type}.svg`;
}

/**
 * Luminancia relativa aproximada de un color hex (#RRGGBB), para elegir el
 * color de texto legible sobre pastillas y paneles del color del tipo.
 */
export function relativeLuminance(hex: string): number {
  const value = hex.replace('#', '');
  const r = parseInt(value.slice(0, 2), 16) / 255;
  const g = parseInt(value.slice(2, 4), 16) / 255;
  const b = parseInt(value.slice(4, 6), 16) / 255;
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/**
 * Color de texto legible sobre el color del tipo: oscuro en colores claros y
 * blanco en colores oscuros.
 */
export function typeTextColor(typeColor: string): string {
  return relativeLuminance(typeColor) > 0.5 ? '#1C1B1F' : '#FFFFFF';
}
