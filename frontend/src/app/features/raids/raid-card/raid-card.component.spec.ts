import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';

import { RaidCardComponent } from './raid-card.component';
import type { Gym } from '@features/gyms/models/gym';
import { Raid, toIsoWithOffset } from '@features/raids/models/raid';

describe('RaidCardComponent', () => {
  const gym: Gym = {
    id: 'gym-1',
    name: 'Gimnasio Norte',
    address: 'Av. Siempreviva 742',
    city: 'Barrancabermeja',
    coordinates: { latitude: 7.06, longitude: -73.85 },
  };

  const raid: Raid = {
    id: 'raid-1',
    gym,
    bossId: 150,
    bossName: 'Mewtwo',
    bossTypes: ['psychic', 'fighting'],
    bossShiny: false,
    bossDark: true,
    sprites: { front_default: 'https://sprite/front.png', front_shiny: 'https://sprite/shiny.png' },
    level: { id: 'nivel-5', description: 'Nivel 5', icon: 'star', status: 'A' },
    gymColor: 'yellow',
    weatherBoosted: false,
    round: 1,
    raidTime: toIsoWithOffset(new Date(2026, 5, 27, 15, 30)),
    confirmedCount: 2,
    confirmedByMe: false,
    canDelete: false,
    createdBy: 'ana',
  };

  let fixture: ComponentFixture<RaidCardComponent>;

  function create(overrides: Partial<Raid> = {}): ComponentFixture<RaidCardComponent> {
    const created = TestBed.createComponent(RaidCardComponent);
    created.componentRef.setInput('raid', { ...raid, ...overrides });
    created.detectChanges();
    fixture = created;
    return created;
  }

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [RaidCardComponent],
      providers: [provideNoopAnimations()],
    });
  });

  afterEach(() => {
    fixture?.destroy();
  });

  it('muestra jefe, gimnasio, hora y confirmados', () => {
    create();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mewtwo');
    expect(text).toContain('Gimnasio Norte');
    expect(text).toContain('Av. Siempreviva 742');
    expect(text).toContain('3:30 PM');
    expect(text).toContain('2 confirmados');
  });

  it('muestra los chips de nivel y ronda', () => {
    create();

    const chips = Array.from(
      fixture.nativeElement.querySelectorAll('.chip') as NodeListOf<HTMLElement>,
    ).map((chip) => chip.textContent?.trim());
    expect(chips).toEqual(['Nivel 5', 'Ronda 1']);
  });

  it('muestra las etiquetas de tipo en español', () => {
    create();

    const labels = Array.from(
      fixture.nativeElement.querySelectorAll('.type-pill-label') as NodeListOf<HTMLElement>,
    ).map((label) => label.textContent?.trim());
    expect(labels).toEqual(['Psíquico', 'Lucha']);
  });

  it('muestra el badge Oscuro y oculta Shiny/clima cuando no aplican', () => {
    create();

    expect(fixture.nativeElement.textContent).toContain('Oscuro');
    expect(fixture.nativeElement.querySelector('.badge-shiny')).toBeNull();
    expect(fixture.nativeElement.querySelector('.badge-weather')).toBeNull();
  });

  it('muestra los badges Shiny y de clima cuando aplican', () => {
    create({ bossShiny: true, weatherBoosted: true });

    expect(fixture.nativeElement.querySelector('.badge-shiny')?.textContent).toContain('Shiny');
    expect(fixture.nativeElement.textContent).toContain('Potenciado por el clima');
  });

  it('usa el chip neutro "Nivel" cuando la raid no trae nivel', () => {
    create({ level: null });

    const chips = Array.from(
      fixture.nativeElement.querySelectorAll('.chip') as NodeListOf<HTMLElement>,
    ).map((chip) => chip.textContent?.trim());
    expect(chips).toEqual(['Nivel', 'Ronda 1']);
  });

  it('muestra el botón de eliminar solo al creador (canDelete)', () => {
    create();
    expect(fixture.nativeElement.querySelector('.delete-button')).toBeNull();

    create({ canDelete: true });
    expect(fixture.nativeElement.querySelector('.delete-button')).not.toBeNull();
  });

  it('pinta el sprite normal y el tinte del primer tipo', () => {
    create();

    const img = fixture.nativeElement.querySelector('.raid-sprite') as HTMLImageElement;
    expect(img.getAttribute('src')).toBe('https://sprite/front.png');
    // Color del tipo psychic (#FA7179) como tinte de la card.
    const tint = (
      fixture.nativeElement.querySelector('.raid-card') as HTMLElement
    ).style.getPropertyValue('--rp-boss-tint');
    expect(tint).toBe('#FA7179');
  });

  it('pinta el sprite shiny cuando la raid es shiny', () => {
    create({ bossShiny: true });

    const img = fixture.nativeElement.querySelector('.raid-sprite') as HTMLImageElement;
    expect(img.getAttribute('src')).toBe('https://sprite/shiny.png');
  });

  it('muestra el icono de fallback cuando la raid no trae sprite', () => {
    create({ sprites: null });

    expect(fixture.nativeElement.querySelector('.raid-sprite')).toBeNull();
    expect(fixture.nativeElement.querySelector('.raid-sprite-fallback')).not.toBeNull();
  });

  it('emite openMap con la raid al hacer click en la card', () => {
    create();
    const emitted: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => emitted.push(r));

    (fixture.nativeElement.querySelector('.raid-card') as HTMLElement).click();

    expect(emitted).toEqual([raid]);
  });

  it('emite openMap con la raid al presionar Enter en la card', () => {
    create();
    const emitted: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => emitted.push(r));

    const card = fixture.nativeElement.querySelector('.raid-card') as HTMLElement;
    card.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));

    expect(emitted).toEqual([raid]);
  });

  it('emite delete con la raid y el evento original del click', () => {
    create({ canDelete: true });
    const emitted: { raid: Raid; event: Event }[] = [];
    fixture.componentInstance.delete.subscribe((payload) => emitted.push(payload));

    (fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement).click();

    expect(emitted.length).toBe(1);
    expect(emitted[0].raid.id).toBe('raid-1');
    expect(emitted[0].event.type).toBe('click');
  });

  it('emite toggleConfirm con la raid y el evento original del click', () => {
    create();
    const emitted: { raid: Raid; event: Event }[] = [];
    fixture.componentInstance.toggleConfirm.subscribe((payload) => emitted.push(payload));

    (fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement).click();

    expect(emitted.length).toBe(1);
    expect(emitted[0].raid).toEqual(raid);
    expect(emitted[0].event.type).toBe('click');
  });

  it('el card reenvía el $event sin stopPropagation: el caller debe cancelarlo', () => {
    // Contrato documentado: el card no corta la propagación; el caller
    // (RaidsComponent) hace stopPropagation en sus handlers para que el clic
    // en eliminar/confirmar no abra el modal de mapa. Aquí se verifica que el
    // evento llega íntegro a la card cuando nadie lo detiene.
    create({ canDelete: true });
    const opened: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => opened.push(r));

    (fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement).click();

    expect(opened.length).toBe(1);
  });

  it('refleja el estado confirmado del botón', () => {
    create({ confirmedByMe: true, confirmedCount: 3 });

    const button = fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement;
    expect(button.textContent).toContain('Quitar confirmación');
    expect(button.getAttribute('aria-pressed')).toBe('true');
    expect(button.classList.contains('confirmed')).toBeTrue();
  });
});
