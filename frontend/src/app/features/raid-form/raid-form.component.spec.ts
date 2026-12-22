import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of, throwError } from 'rxjs';

import { RaidFormComponent } from './raid-form.component';
import { GymSelectionService } from '@features/gyms/gym-selection.service';
import { LevelService } from '@features/levels/level.service';
import { PokemonsService } from '@features/pokemons/pokemons.service';
import { RaidsService } from '@features/raids/raids.service';
import { Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import type { Gym } from '@features/gyms/models/gym';
import type { Level } from '@features/levels/models/level';
import { RaidCreateRequest, toIsoWithOffset } from '@features/raids/models/raid';

/**
 * Crea el fixture, resuelve la petición del catálogo de niveles que dispara
 * `httpResource` al crearse y deja el template al día: la entrega de la respuesta
 * viaja en un microtask, no es síncrona.
 */
async function createFixtureWithLevels(
  levels: Level[],
): Promise<ComponentFixture<RaidFormComponent>> {
  const fixture = TestBed.createComponent(RaidFormComponent);
  fixture.detectChanges();
  TestBed.inject(HttpTestingController)
    .expectOne((request) => request.url.endsWith('/api/v1/levels'))
    .flush(levels);
  await Promise.resolve();
  fixture.detectChanges();
  return fixture;
}

describe('RaidFormComponent - clima potenciado, nombre del jefe y snackbar', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
    status: 'ACTIVO',
  };

  const level: Level = { id: 'nivel-3', description: 'Nivel 3', icon: 'star', status: 'A' };

  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RaidFormComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          // RaidFormComponent y PokemonSearchComponent leen con `httpResource`: el mock solo
          // aporta los descriptores de petición y la respuesta se resuelve con HttpTestingController.
          provide: LevelService,
          useValue: { getLevelsRequest: () => ({ url: '/api/v1/levels' }) },
        },
        {
          provide: PokemonsService,
          useValue: {
            // PokemonSearchComponent lee el catálogo con `httpResource`: el mock solo
            // necesita proveer los descriptores de petición del servicio real.
            searchPokemonsRequest: (search: string) => ({
              url: '/api/v1/pokemons',
              params: { search, page: 0, size: 20 },
            }),
            getPokemonRequest: (id: number) => ({ url: `/api/v1/pokemons/${id}` }),
          },
        },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
        { provide: RaidsService, useValue: { createRaid: jasmine.createSpy('createRaid') } },
        provideNoopAnimations(),
      ],
    });
    TestBed.inject(GymSelectionService).select(gym);
    httpMock = TestBed.inject(HttpTestingController);
  });

  it('muestra el clima como checkbox dentro de la card del jefe, junto a Shiny y Oscuro', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    component.onPokemonSelected({
      id: 6,
      name: 'charizard',
      types: ['fire', 'flying'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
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
    // La rejilla del formulario ya no contiene checkboxes: el de "URL mapa"
    // se eliminó junto con la generación local del texto.
    const formGridCheckboxes = Array.from(
      fixture.nativeElement.querySelectorAll(
        '.form-grid > mat-checkbox label',
      ) as NodeListOf<Element>,
    ).map((l) => l.textContent?.trim());
    expect(formGridCheckboxes).toEqual([]);
  });

  it('las opciones de color del gimnasio no incluyen emojis', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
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
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.boss-name')?.textContent?.trim()).toBe('Pikachu');
  });

  it('carga los niveles en el selector y cancela la petición al destruir el componente', async () => {
    const pending = TestBed.createComponent(RaidFormComponent);
    pending.detectChanges();
    const request = httpMock.expectOne((r) => r.url.endsWith('/api/v1/levels'));
    expect(request.cancelled).toBeFalse();

    // El usuario abandona la pantalla antes de que responda: no queda petición huérfana.
    pending.destroy();
    expect(request.cancelled).toBeTrue();

    const fixture = await createFixtureWithLevels([level]);
    // Las opciones del `mat-select` se renderizan de forma lazy al abrirse; la señal que
    // las alimenta es la que prueba que el recurso entregó el catálogo.
    expect(fixture.componentInstance.levels()).toEqual([level]);
  });

  it('informa al usuario cuando la carga del catálogo de niveles falla', async () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    httpMock
      .expectOne((r) => r.url.endsWith('/api/v1/levels'))
      .flush(null, { status: 500, statusText: 'Server Error' });
    await Promise.resolve();
    fixture.detectChanges();

    const alert = fixture.nativeElement.querySelector('.levels-error');
    expect(alert).toBeTruthy();
    expect(alert.textContent).toContain('No se pudieron cargar los niveles');
    expect(fixture.componentInstance.levels()).toEqual([]);
  });

  it('sin jefe muestra el placeholder con la misma estructura que la card con jefe', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const el: HTMLElement = fixture.nativeElement;

    // Mis ma dos zonas que la card con jefe: izquierda con N°--- y mensaje,
    // panel lateral neutro con el icono centrado y sin toggles.
    expect(el.querySelector('.boss-number')?.textContent).toContain('N°---');
    expect(el.querySelector('.boss-name')?.textContent).toContain(
      'Selecciona un jefe de incursión.',
    );
    expect(el.querySelector('.boss-panel .boss-empty-icon')).not.toBeNull();
    expect(el.querySelector('.boss-toggles')).toBeNull();

    // Al seleccionar un jefe, el placeholder desaparece y vuelve la card con datos.
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
    fixture.detectChanges();
    expect(el.querySelector('.boss-number')?.textContent).toContain('N°025');
    expect(el.querySelector('.boss-empty-icon')).toBeNull();
  });

  it('al enviar con el formulario inválido marca los campos como tocados y muestra los errores', async () => {
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    component.onPokemonSelected({
      id: 25,
      name: 'pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
    // Sin nivel, sin color y con una hora que no cumple el formato HH:MM:
    // el formulario es inválido.
    component.timeControl.setValue('9:30');
    expect(component.form.valid).toBeFalse();

    component.onSubmit();
    fixture.detectChanges();

    // markAllAsTouched: todos los campos quedan marcados como tocados.
    expect(component.levelIdControl.touched).toBeTrue();
    expect(component.gymColorControl.touched).toBeTrue();
    expect(component.timeControl.touched).toBeTrue();
    // El error de formato de la hora (que sí tiene mensaje en la plantilla) es visible.
    expect(fixture.nativeElement.querySelector('mat-error')?.textContent).toContain(
      'La hora debe tener el formato HH:MM',
    );

    // No se creó ninguna raid.
    const createRaid = TestBed.inject(RaidsService).createRaid as unknown as jasmine.Spy;
    expect(createRaid).not.toHaveBeenCalled();
  });
});

describe('RaidFormComponent - validaciones de ronda y confirmados', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
    status: 'ACTIVO',
  };

  const level: Level = { id: 'nivel-3', description: 'Nivel 3', icon: 'star', status: 'A' };

  let selection: InstanceType<typeof GymSelectionService>;

  /** Rellena el resto del formulario para que la validez dependa solo del campo probado. */
  function makeFormValid(component: RaidFormComponent): void {
    component.onPokemonSelected({
      id: 1,
      name: 'Pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
    component.levelIdControl.setValue(level.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('21:30');
  }

  function submitButton(fixture: { nativeElement: HTMLElement }): HTMLButtonElement {
    return fixture.nativeElement.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RaidFormComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          // RaidFormComponent y PokemonSearchComponent leen con `httpResource`: el mock solo
          // aporta los descriptores de petición y la respuesta se resuelve con HttpTestingController.
          provide: LevelService,
          useValue: { getLevelsRequest: () => ({ url: '/api/v1/levels' }) },
        },
        {
          provide: PokemonsService,
          useValue: {
            // PokemonSearchComponent lee el catálogo con `httpResource`: el mock solo
            // necesita proveer los descriptores de petición del servicio real.
            searchPokemonsRequest: (search: string) => ({
              url: '/api/v1/pokemons',
              params: { search, page: 0, size: 20 },
            }),
            getPokemonRequest: (id: number) => ({ url: `/api/v1/pokemons/${id}` }),
          },
        },
        { provide: Router, useValue: { navigate: jasmine.createSpy('navigate') } },
        { provide: MatSnackBar, useValue: { open: jasmine.createSpy('open') } },
        { provide: RaidsService, useValue: { createRaid: jasmine.createSpy('createRaid') } },
        provideNoopAnimations(),
      ],
    });
    selection = TestBed.inject(GymSelectionService);
    selection.select(gym);
  });

  it('los campos ronda y confirmados muestran el valor por defecto 1', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    expect(fixture.componentInstance.roundControl.value).toBe(1);
    expect(fixture.componentInstance.confirmedControl.value).toBe(1);
    expect(fixture.componentInstance.roundControl.valid).toBeTrue();
    expect(fixture.componentInstance.confirmedControl.valid).toBeTrue();
  });

  it('la card del jefe muestra número, tipos, panel y sin corazón', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    fixture.componentInstance.onPokemonSelected({
      id: 25,
      name: 'Pikachu',
      types: ['electric'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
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
    const fixture = TestBed.createComponent(RaidFormComponent);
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

  it('ronda 0 es inválida (mínimo 1) y deshabilita "Crear raid"', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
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

  it('ronda 7 es inválida (máximo 6) y deshabilita "Crear raid"', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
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
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    component.roundControl.setValue(6);
    fixture.detectChanges();
    expect(component.roundControl.valid).toBeTrue();
  });

  it('confirmados 0 es inválido (mínimo 1) y deshabilita "Crear raid"', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    component.confirmedControl.setValue(0);
    fixture.detectChanges();
    expect(component.confirmedControl.hasError('min')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });

  it('confirmados 21 es inválido (máximo 20) y deshabilita "Crear raid"', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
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
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    component.confirmedControl.setValue(20);
    fixture.detectChanges();
    expect(component.confirmedControl.valid).toBeTrue();
  });

  it('un valor no numérico (texto pegado) invalida ronda y confirmados', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();
    const component = fixture.componentInstance;
    makeFormValid(component);
    fixture.detectChanges();

    // Violación de tipo intencional: se pega texto en campos numéricos para
    // probar el validador `notNumeric`.
    component.roundControl.setValue('abc' as unknown as number);
    component.confirmedControl.setValue('3abc' as unknown as number);
    fixture.detectChanges();

    expect(component.roundControl.hasError('notNumeric')).toBeTrue();
    expect(component.confirmedControl.hasError('notNumeric')).toBeTrue();
    expect(submitButton(fixture).disabled).toBeTrue();
  });
});

describe('RaidFormComponent - crear raid', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7, longitude: -73 },
    status: 'ACTIVO',
  };

  const level: Level = { id: 'nivel-3', description: 'Nivel 3', icon: 'star', status: 'A' };

  let createRaid: jasmine.Spy;
  let navigate: jasmine.Spy;
  let snackBarOpen: jasmine.Spy;

  beforeEach(() => {
    createRaid = jasmine.createSpy('createRaid').and.returnValue(of({ id: 'raid-1' }));
    navigate = jasmine.createSpy('navigate');
    snackBarOpen = jasmine.createSpy('open');
    TestBed.configureTestingModule({
      imports: [RaidFormComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          // RaidFormComponent y PokemonSearchComponent leen con `httpResource`: el mock solo
          // aporta los descriptores de petición y la respuesta se resuelve con HttpTestingController.
          provide: LevelService,
          useValue: { getLevelsRequest: () => ({ url: '/api/v1/levels' }) },
        },
        {
          provide: PokemonsService,
          useValue: {
            // PokemonSearchComponent lee el catálogo con `httpResource`: el mock solo
            // necesita proveer los descriptores de petición del servicio real.
            searchPokemonsRequest: (search: string) => ({
              url: '/api/v1/pokemons',
              params: { search, page: 0, size: 20 },
            }),
            getPokemonRequest: (id: number) => ({ url: `/api/v1/pokemons/${id}` }),
          },
        },
        { provide: RaidsService, useValue: { createRaid } },
        { provide: Router, useValue: { navigate } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
        provideNoopAnimations(),
      ],
    });
    TestBed.inject(GymSelectionService).select(gym);
  });

  function fillValidForm(component: RaidFormComponent): void {
    component.onPokemonSelected({
      id: 150,
      name: 'mewtwo',
      types: ['psychic'],
      sprites: { front_default: 'a.png', front_shiny: 'b.png' },
    });
    component.levelIdControl.setValue(level.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('15:30');
  }

  it('el botón Crear raid está deshabilitado mientras el formulario es inválido', () => {
    const fixture = TestBed.createComponent(RaidFormComponent);
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('.create-button') as HTMLButtonElement;
    expect(button).toBeTruthy();
    expect(button.disabled).toBeTrue();
  });

  it('sin jefe seleccionado los botones permanecen deshabilitados aunque el resto del formulario sea válido', async () => {
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    // Todo el formulario es válido salvo el jefe: el gate lo aporta la señal
    // `pokemon`, no la validación del FormGroup.
    component.levelIdControl.setValue(level.id);
    component.gymColorControl.setValue('yellow');
    component.timeControl.setValue('15:30');
    fixture.detectChanges();

    expect(component.form.valid).toBeTrue();
    const submit = fixture.nativeElement.querySelector(
      'button[type="submit"]',
    ) as HTMLButtonElement;
    const createButton = fixture.nativeElement.querySelector('.create-button') as HTMLButtonElement;
    expect(submit.disabled).toBeTrue();
    expect(createButton.disabled).toBeTrue();

    // Aunque se invoque directamente, la creación corta sin efecto por la
    // ausencia de jefe.
    component.createRaid();
    expect(createRaid).not.toHaveBeenCalled();
  });

  it('crea la raid con la hora en ISO-8601 con offset y navega a /raids', async () => {
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    fillValidForm(component);
    fixture.detectChanges();
    expect(
      (fixture.nativeElement.querySelector('.create-button') as HTMLButtonElement).disabled,
    ).toBeFalse();

    component.createRaid();

    expect(createRaid).toHaveBeenCalledTimes(1);
    const request = createRaid.calls.mostRecent().args[0] as RaidCreateRequest;
    expect(request.gymId).toBe(gym.id);
    expect(request.levelId).toBe(level.id);
    expect(request.bossId).toBe(150);
    expect(request.bossName).toBe('Mewtwo');
    expect(request.bossTypes).toEqual(['psychic']);
    expect(request.initialConfirmed).toBe(1);
    const now = new Date();
    expect(request.raidTime).toBe(
      toIsoWithOffset(new Date(now.getFullYear(), now.getMonth(), now.getDate(), 15, 30, 0)),
    );
    expect(navigate).toHaveBeenCalledWith(['/raids']);
  });

  it('una hora con formato inválido invalida el campo y deshabilita crear la raid', async () => {
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    fillValidForm(component);
    // Simula un navegador sin soporte de `type="time"` o un valor pegado.
    component.timeControl.setValue('9:5');
    fixture.detectChanges();

    expect(component.timeControl.hasError('pattern')).toBeTrue();
    expect(component.form.valid).toBeFalse();
    const submit = fixture.nativeElement.querySelector(
      'button[type="submit"]',
    ) as HTMLButtonElement;
    const createButton = fixture.nativeElement.querySelector('.create-button') as HTMLButtonElement;
    expect(submit.disabled).toBeTrue();
    expect(createButton.disabled).toBeTrue();

    // Aunque se invoque directamente, no se crea ninguna raid.
    component.createRaid();
    expect(createRaid).not.toHaveBeenCalled();
  });

  it('restaura el botón si la navegación falla después de una creación exitosa', async () => {
    // `Router.navigate` resuelve `false` cuando la navegación no llega a realizarse
    // (cancelada o fallida): la publicación tuvo éxito pero el usuario se queda en
    // el formulario y el botón no puede quedarse bloqueado.
    navigate.and.resolveTo(false);
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    fillValidForm(component);
    fixture.detectChanges();

    component.createRaid();
    fixture.detectChanges();

    expect(createRaid).toHaveBeenCalledTimes(1);
    expect(navigate).toHaveBeenCalledWith(['/raids']);
    expect(component.creating()).toBeFalse();
    const createButton = fixture.nativeElement.querySelector('.create-button') as HTMLButtonElement;
    expect(createButton.disabled).toBeFalse();

    // Reintento disponible: el botón vuelve a aceptar una nueva creación.
    createRaid.and.returnValue(of({ id: 'raid-2' }));
    component.createRaid();
    expect(createRaid).toHaveBeenCalledTimes(2);
  });

  it('muestra el error del backend y permanece en el formulario si la creación es rechazada', async () => {
    createRaid.and.returnValue(
      throwError(() => ({
        status: 400,
        error: {
          message: 'La hora de la raid no puede ser anterior a la hora actual del servidor',
        },
      })),
    );
    const fixture = await createFixtureWithLevels([level]);
    const component = fixture.componentInstance;
    fillValidForm(component);

    component.createRaid();

    expect(snackBarOpen).toHaveBeenCalled();
    const args = snackBarOpen.calls.mostRecent().args;
    expect(args[0]).toContain('anterior a la hora actual');
    expect(navigate).not.toHaveBeenCalled();
    expect(component.creating()).toBeFalse();
  });
});
