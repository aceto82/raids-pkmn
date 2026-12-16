import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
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
});