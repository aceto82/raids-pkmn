import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
  pokemonTypeColor,
  pokemonTypeLabel,
  typeTextColor,
} from './pokemon-type-colors';

describe('POKEMON_TYPE_COLORS', () => {
  it('define color para grass y poison (tipos usados en la card)', () => {
    expect(POKEMON_TYPE_COLORS.grass).toBeDefined();
    expect(POKEMON_TYPE_COLORS.poison).toBeDefined();
  });

  it('cubre los 18 tipos con color y etiqueta', () => {
    expect(Object.keys(POKEMON_TYPE_COLORS).length).toBe(18);
    expect(Object.keys(POKEMON_TYPE_LABELS).length).toBe(18);
  });

  it('elige texto oscuro en colores claros y blanco en oscuros', () => {
    expect(typeTextColor(POKEMON_TYPE_COLORS.grass)).toBe('#1C1B1F');
    expect(typeTextColor(POKEMON_TYPE_COLORS.dark)).toBe('#FFFFFF');
  });

  it('resuelve el color y la etiqueta de un tipo conocido', () => {
    expect(pokemonTypeColor('grass')).toBe(POKEMON_TYPE_COLORS.grass);
    expect(pokemonTypeColor('poison')).toBe(POKEMON_TYPE_COLORS.poison);
    expect(pokemonTypeLabel('grass')).toBe(POKEMON_TYPE_LABELS.grass);
    expect(pokemonTypeLabel('psychic')).toBe(POKEMON_TYPE_LABELS.psychic);
  });

  it('cae en el color de normal y en el propio nombre para tipos desconocidos', () => {
    expect(pokemonTypeColor('desconocido')).toBe(POKEMON_TYPE_COLORS.normal);
    expect(pokemonTypeColor('')).toBe(POKEMON_TYPE_COLORS.normal);
    expect(pokemonTypeLabel('desconocido')).toBe('desconocido');
    expect(pokemonTypeLabel('')).toBe('');
  });
});
