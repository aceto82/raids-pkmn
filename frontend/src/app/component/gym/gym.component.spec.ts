import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of, throwError } from 'rxjs';

import { GymComponent } from './gym.component';
import { GymSelectionService } from '../../service/gym-selection.service';
import { NivelesService } from '../../service/niveles.service';
import { PokemonsService } from '../../service/pokemons.service';
import { RaidsService } from '../../service/raids.service';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Gym } from '../../models/gym';
import { Nivel } from '../../models/nivel';
import { RaidCreateRequest, toIsoWithOffset } from '../../models/raid';

describe('GymComponent - clima potenciado, nombre del jefe y snackbar', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
  };

  const nivel: Nivel = { id: 'nivel-3', descripcion: 'Nivel 3', icono: 'star', estado: 'A' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GymComponent],
      providers: [
        { provide: NivelesService, useValue: { getNiveles: () => of([nivel]) } },
        {
          provide: PokemonsService,
          useValue: {
            searchPokemons: () =>
              of({ content: [], totalPages: 0, totalElements: 0, number: 0, size: 20 }),
            getPokemon: () => of(null),
          },
        },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: Clipboard, useValue: { copy: jasmine.createSpy('copy').and.returnValue(true) } },
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
        { provide: RaidsService, useValue: { createRaid: jasmine.createSpy('createRaid') } },
        provideNoopAnimations(),
      ],
    });
    TestBed.inject(GymSelectionService).select(gym);
  });

  it('muestra el clima como checkbox dentro de la card del jefe, junto a Shiny y Oscuro', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.onPokemonSelected({
      id: 6,
      name: 'charizard',
      types: ['fire', 'flying'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    fixture.detectChanges();

    const toggles = fixture.nativeElement.querySelector('.boss-toggles');
    const checkboxLabels = Array.from(
      toggles.querySelectorAll('mat-checkbox label') as NodeListOf<Element>,
    ).map((l) => l.textContent?.trim());
    expect(checkboxLabels).toEqual(['Shiny', 'Oscuro', 'Clima potenciado']);
    expect(component.weatherControl.value).toBeFalse();

    // El checkbox de clima ya no está en la rejilla del formulario y no existe
    // ningún campo de texto para el clima.
    const fieldLabels = Array.from(
      fixture.nativeElement.querySelectorAll('mat-form-field mat-label') as NodeListOf<Element>,
    ).map((l) => l.textContent?.trim());
    expect(fieldLabels).not.toContain('Clima');
    const formGridCheckboxes = Array.from(
      fixture.nativeElement.querySelectorAll(
        '.form-grid > mat-checkbox label',
      ) as NodeListOf<Element>,
    ).map((l) => l.textContent?.trim());
    expect(formGridCheckboxes).toEqual(['URL mapa']);
  });

  it('las opciones de color del gimnasio no incluyen emojis', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const fields = Array.from(
      fixture.nativeElement.querySelectorAll('mat-form-field') as NodeListOf<Element>,
    );
    const colorField = fields.find(
      (f) => f.querySelector('mat-label')?.textContent?.trim() === 'Color del gimnasio',
    );
    const selectEl = colorField?.querySelector('mat-select') as HTMLElement | null;
    selectEl?.click();
    fixture.detectChanges();

    const options = Array.from(document.querySelectorAll('mat-option')).map((o) =>
      o.textContent?.trim(),
    );
    expect(options).toEqual(['Amarillo', 'Azul', 'Rojo', 'Blanco']);
  });

  it('el nombre del jefe se muestra con mayúscula inicial en la card', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.boss-name')?.textContent?.trim()).toBe('Pikachu');
  });

  it('el aviso de copiado incluye la acción Cerrar', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.onPokemonSelected({
      id: 25,
      name: 'pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    component.levelIdControl.setValue(nivel.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('21:30');

    component.generate();

    const open = TestBed.inject(MatSnackBar).open as unknown as jasmine.Spy;
    const args = open.calls.mostRecent().args;
    expect(args[0]).toBe('Texto copiado al portapapeles');
    expect(args[1]).toBe('Cerrar');
  });
});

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
            searchPokemons: () =>
              of({ content: [], totalPages: 0, totalElements: 0, number: 0, size: 20 }),
            getPokemon: () => of(null),
          },
        },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: Clipboard, useValue: { copy: jasmine.createSpy('copy').and.returnValue(true) } },
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
        { provide: RaidsService, useValue: { createRaid: jasmine.createSpy('createRaid') } },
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

  it('el sprite del jefe alterna entre la ilustración oficial normal y shiny', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'Pikachu',
      types: ['electric'],
      sprites: {
        front_default: 'https://example.com/art.png',
        front_shiny: 'https://example.com/shiny.png',
      },
    });
    fixture.detectChanges();

    const img: HTMLImageElement = fixture.nativeElement.querySelector('.boss-sprite');
    expect(img.getAttribute('src')).toContain('art.png');

    fixture.componentInstance.bossShinyControl.setValue(true);
    fixture.detectChanges();
    expect(img.getAttribute('src')).toContain('shiny.png');

    fixture.componentInstance.bossShinyControl.setValue(false);
    fixture.detectChanges();
    expect(img.getAttribute('src')).toContain('art.png');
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

describe('GymComponent - publicar raid', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
  };

  const nivel: Nivel = { id: 'nivel-3', descripcion: 'Nivel 3', icono: 'star', estado: 'A' };

  let createRaid: jasmine.Spy;
  let navigate: jasmine.Spy;
  let snackBarOpen: jasmine.Spy;

  beforeEach(() => {
    createRaid = jasmine.createSpy('createRaid').and.returnValue(of({ id: 'raid-1' } as never));
    navigate = jasmine.createSpy('navigate');
    snackBarOpen = jasmine.createSpy('open');
    TestBed.configureTestingModule({
      imports: [GymComponent],
      providers: [
        { provide: NivelesService, useValue: { getNiveles: () => of([nivel]) } },
        {
          provide: PokemonsService,
          useValue: {
            searchPokemons: () =>
              of({ content: [], totalPages: 0, totalElements: 0, number: 0, size: 20 }),
            getPokemon: () => of(null),
          },
        },
        { provide: RaidsService, useValue: { createRaid } },
        { provide: Router, useValue: { navigate } },
        { provide: Clipboard, useValue: { copy: jasmine.createSpy('copy').and.returnValue(true) } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        provideNoopAnimations(),
      ],
    });
    TestBed.inject(GymSelectionService).select(gym);
  });

  function fillValidForm(component: GymComponent): void {
    component.onPokemonSelected({
      id: 150,
      name: 'mewtwo',
      types: ['psychic'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    } as never);
    component.levelIdControl.setValue(nivel.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('15:30');
  }

  it('el botón Publicar raid está deshabilitado mientras el formulario es inválido', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('.publish-button') as HTMLButtonElement;
    expect(button).toBeTruthy();
    expect(button.disabled).toBeTrue();
  });

  it('publica la raid con la hora en ISO-8601 con offset y navega a /raids', () => {
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    fillValidForm(component);
    fixture.detectChanges();
    expect(
      (fixture.nativeElement.querySelector('.publish-button') as HTMLButtonElement).disabled,
    ).toBeFalse();

    component.publish();

    expect(createRaid).toHaveBeenCalledTimes(1);
    const request = createRaid.calls.mostRecent().args[0] as RaidCreateRequest;
    expect(request.gymId).toBe(gym.id);
    expect(request.nivelId).toBe(nivel.id);
    expect(request.bossName).toBe('Mewtwo');
    expect(request.bossTypes).toEqual(['psychic']);
    expect(request.initialConfirmed).toBe(1);
    const now = new Date();
    expect(request.raidTime).toBe(
      toIsoWithOffset(new Date(now.getFullYear(), now.getMonth(), now.getDate(), 15, 30, 0)),
    );
    expect(navigate).toHaveBeenCalledWith(['/raids']);
  });

  it('muestra el error del backend y permanece en el formulario si la publicación es rechazada', () => {
    createRaid.and.returnValue(
      throwError(() => ({
        status: 400,
        error: {
          message: 'La hora de la raid no puede ser anterior a la hora actual del servidor',
        },
      })),
    );
    const fixture = TestBed.createComponent(GymComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    fillValidForm(component);

    component.publish();

    expect(snackBarOpen).toHaveBeenCalled();
    const args = snackBarOpen.calls.mostRecent().args;
    expect(args[0]).toContain('anterior a la hora actual');
    expect(navigate).not.toHaveBeenCalled();
    expect(component.publishing()).toBeFalse();
  });
});
