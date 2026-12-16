import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of } from 'rxjs';

import { GymComponent } from './gym.component';
import { GymSelectionService } from '../../service/gym-selection.service';
import { NivelesService } from '../../service/niveles.service';
import { PokemonsService } from '../../service/pokemons.service';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Gym } from '../../models/gym';
import { Nivel } from '../../models/nivel';

describe('GymComponent - validaciones de ronda y confirmados', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
  };

  const nivel: Nivel = { id: 'nivel-3', descripcion: 'Nivel 3', icono: 'star', estado: 'A' };

  let selection: InstanceType<typeof GymSelectionService>;

  /** Rellena el resto del formulario para que la validez dependa solo del campo probado. */
  function makeFormValid(component: GymComponent): void {
    component.onPokemonSelected({
      id: 1,
      name: 'Pikachu',
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    component.levelIdControl.setValue(nivel.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('21:30');
  }

  function submitButton(fixture: { nativeElement: HTMLElement }): HTMLButtonElement {
    return fixture.nativeElement.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GymComponent],
      providers: [
        { provide: NivelesService, useValue: { getNiveles: () => of([nivel]) } },
        {
          provide: PokemonsService,
          useValue: {
            searchPokemons: () => of({ content: [], totalPages: 0, totalElements: 0, number: 0, size: 20 }),
            getPokemon: () => of(null),
          },
        },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: Clipboard, useValue: { copy: jasmine.createSpy('copy').and.returnValue(true) } },
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
        provideNoopAnimations(),
      ],
    });
    selection = TestBed.inject(GymSelectionService);
    selection.select(gym);
  });

  it('los campos ronda y confirmados muestran el valor por defecto 1', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    expect(fixture.componentInstance.roundControl.value).toBe(1);
    expect(fixture.componentInstance.confirmedControl.value).toBe(1);
    expect(fixture.componentInstance.roundControl.valid).toBeTrue();
    expect(fixture.componentInstance.confirmedControl.valid).toBeTrue();
  });

  it('la card del jefe muestra número, tipos, panel y sin corazón', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'Pikachu',
      types: ['electric'],
      spriteUrl: 'https://example.com/pikachu.png',
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    fixture.detectChanges();

    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('.boss-number')?.textContent).toContain('N°025');
    expect(el.querySelectorAll('.type-pill').length).toBe(1);
    expect(el.querySelector('.type-pill-label')?.textContent).toBe('Eléctrico');
    expect(el.querySelector('.boss-panel')).not.toBeNull();
    expect(el.querySelector('.boss-watermark')).not.toBeNull();
    // El diseño de Figma incluye un corazón de favorito: la card no lo muestra.
    expect(el.innerHTML).not.toContain('favorite');
  });

  it('el sprite cae al sprite clásico si la official-artwork falla', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'Pikachu',
      types: ['electric'],
      spriteUrl: 'https://example.com/art.png',
      sprites: {
        front_default: 'https://example.com/art.png',
        front_shiny: 'https://example.com/shiny.png',
      },
    } as never);
    fixture.detectChanges();

    const img: HTMLImageElement = fixture.nativeElement.querySelector('.boss-sprite');
    expect(img.getAttribute('src')).toContain('art.png');

    img.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(img.getAttribute('src')).toContain('sprites/pokemon/25.png');
  });

  it('ronda 0 es inválida (mínimo 1) y deshabilita "Generar formato"', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();
    expect(submitButton(fixture).disabled).toBeFalse();

    component.roundControl.setValue(0);
    fixture.detectChanges();
    expect(component.roundControl.hasError('min')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });

  it('ronda 7 es inválida (máximo 6) y deshabilita "Generar formato"', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    component.roundControl.setValue(7);
    fixture.detectChanges();
    expect(component.roundControl.hasError('max')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });

  it('ronda 6 es válida', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    component.roundControl.setValue(6);
    fixture.detectChanges();
    expect(component.roundControl.valid).toBeTrue();
  });

  it('confirmados 0 es inválido (mínimo 1) y deshabilita "Generar formato"', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    component.confirmedControl.setValue(0);
    fixture.detectChanges();
    expect(component.confirmedControl.hasError('min')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });

  it('confirmados 21 es inválido (máximo 20) y deshabilita "Generar formato"', () => {
    const fixture = TestBed.createComponent(GymComponent);
fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    component.confirmedControl.setValue(21);
    fixture.detectChanges();
    expect(component.confirmedControl.hasError('max')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });

  it('confirmados 20 es válido', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    component.confirmedControl.setValue(20);
    fixture.detectChanges();
    expect(component.confirmedControl.valid).toBeTrue();
  });

  it('un valor no numérico (texto pegado) invalida ronda y confirmados', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    component.roundControl.setValue('abc' as never);
    component.confirmedControl.setValue('3abc' as never);
    fixture.detectChanges();

    expect(component.roundControl.hasError('notNumeric')).toBeTrue();
    expect(component.confirmedControl.hasError('notNumeric')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });
});