import { GYM_COLORS } from './raid-form';

describe('GYM_COLORS', () => {
  it('define el color de los cuatro colores de gimnasio', () => {
    expect(GYM_COLORS).toEqual({
      yellow: '#FFCB05',
      blue: '#1E5AA8',
      red: '#E3350D',
      white: '#919AA2',
    });
  });
});
