import { TestBed } from '@angular/core/testing';

import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
  relativeLuminance,
  type PokemonTypeName,
} from '../../../models/pokemon-type-colors';

import { TypePillComponent } from './type-pill.component';

const ALL_TYPES = Object.keys(POKEMON_TYPE_COLORS) as PokemonTypeName[];

/** El DOM serializa los colores como `rgb(r, g, b)`. */
function rgb(hex: string): string {
  const v = hex.replace('#', '');
  return `rgb(${parseInt(v.slice(0, 2), 16)}, ${parseInt(v.slice(2, 4), 16)}, ${parseInt(
    v.slice(4, 6),
    16,
  )})`;
}

describe('TypePillComponent', () => {
  function create(type: string) {
    const fixture = TestBed.createComponent(TypePillComponent);
    fixture.componentRef.setInput('type', type);
    fixture.detectChanges();
    return fixture;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [TypePillComponent] });
  });

  ALL_TYPES.forEach((type) => {
    it(`resuelve color, etiqueta e icono del tipo ${type}`, () => {
      const fixture = create(type);

      const pill = fixture.nativeElement.querySelector('.type-pill') as HTMLElement;
      expect(pill.style.background).toBe(rgb(POKEMON_TYPE_COLORS[type]));
      expect(pill.querySelector('.type-pill-label')?.textContent?.trim()).toBe(
        POKEMON_TYPE_LABELS[type],
      );
      const img = pill.querySelector('.type-pill-icon img') as HTMLImageElement;
      expect(img.getAttribute('src')).toBe(`assets/type-icons/${type}.svg`);
    });

    it(`elige el color de texto legible para ${type} según su luminancia`, () => {
      const fixture = create(type);

      const pill = fixture.nativeElement.querySelector('.type-pill') as HTMLElement;
      const expected = relativeLuminance(POKEMON_TYPE_COLORS[type]) > 0.5 ? '#1C1B1F' : '#FFFFFF';
      expect(pill.style.color).toBe(rgb(expected));
    });
  });

  it('usa contraste oscuro sobre tipos claros (electric) y blanco sobre oscuros (dark)', () => {
    const light = create('electric');
    expect((light.nativeElement.querySelector('.type-pill') as HTMLElement).style.color).toBe(
      rgb('#1C1B1F'),
    );

    const dark = create('dark');
    expect((dark.nativeElement.querySelector('.type-pill') as HTMLElement).style.color).toBe(
      rgb('#FFFFFF'),
    );
  });

  it('cae en el fallback gris con el nombre crudo para tipos desconocidos', () => {
    const fixture = create('desconocido');

    const pill = fixture.nativeElement.querySelector('.type-pill') as HTMLElement;
    expect(pill.style.background).toBe(rgb('#919AA2'));
    expect(pill.querySelector('.type-pill-label')?.textContent?.trim()).toBe('desconocido');
  });
});
