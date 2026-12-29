import { Mock } from 'vitest';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatSnackBar } from '@angular/material/snack-bar';

import { environment } from '@env/environment';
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
    status: 'ACTIVO',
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
  let clipboardCopy: Mock;
  let snackBarOpen: Mock;

  function create(overrides: Partial<Raid> = {}): ComponentFixture<RaidCardComponent> {
    const created = TestBed.createComponent(RaidCardComponent);
    created.componentRef.setInput('raid', { ...raid, ...overrides });
    created.detectChanges();
    fixture = created;
    return created;
  }

  beforeEach(() => {
    // El mock simula una escritura exitosa; el test de fallo la revierte a `false`.
    clipboardCopy = vi.fn().mockReturnValue(true);
    snackBarOpen = vi.fn();
    TestBed.configureTestingModule({
      imports: [RaidCardComponent],
      providers: [
        provideNoopAnimations(),
        { provide: Clipboard, useValue: { copy: clipboardCopy } },
        { provide: MatSnackBar, useValue: { open: snackBarOpen } },
      ],
    });
  });

  afterEach(() => {
    fixture?.destroy();
  });

  it('muestra jefe, gimnasio, hora y la barra de progreso de confirmados', () => {
    create();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mewtwo');
    expect(text).toContain('Gimnasio Norte');
    expect(text).toContain('Av. Siempreviva 742');
    expect(text).toContain('3:30 PM');
    expect(text).not.toContain('2 confirmados');
    expect(text).toContain('2 de 20');

    const track = fixture.nativeElement.querySelector('.progress-track') as HTMLElement;
    expect(track.getAttribute('role')).toBe('progressbar');
    expect(track.getAttribute('aria-valuenow')).toBe('2');
    expect(track.getAttribute('aria-valuemax')).toBe('20');
    expect(track.getAttribute('aria-valuetext')).toBe('2 de 20 confirmados');
    const fill = fixture.nativeElement.querySelector('.progress-fill') as HTMLElement;
    expect(fill.style.width).toBe('10%');
    // La barra usa el primary del tema (--rp-accent, #611dd0 en claro).
    expect(getComputedStyle(fill).backgroundColor).toBe('rgb(97, 29, 208)');
  });

  it('pone la fila de progreso arriba de la de hora y acciones', () => {
    create();

    const footer = fixture.nativeElement.querySelector('.raid-footer') as HTMLElement;
    expect(footer.children[0].classList.contains('raid-progress-row')).toBeTruthy();
    expect(footer.children[1].classList.contains('raid-footer-top')).toBeTruthy();
    expect(footer.querySelector('.raid-progress-row .confirm-button')).not.toBeNull();
  });

  it('pinta el icono del gimnasio con el color del equipo', () => {
    create();

    const icon = fixture.nativeElement.querySelector('.gym-icon') as HTMLElement;
    expect(icon.style.color).toBe('rgb(255, 203, 5)');
    expect(icon.closest('.gym-icon-chip')).not.toBeNull();

    create({ gymColor: 'blue' });
    expect((fixture.nativeElement.querySelector('.gym-icon') as HTMLElement).style.color).toBe(
      'rgb(30, 90, 168)',
    );

    create({ gymColor: 'red' });
    expect((fixture.nativeElement.querySelector('.gym-icon') as HTMLElement).style.color).toBe(
      'rgb(227, 53, 13)',
    );

    create({ gymColor: 'white' });
    expect((fixture.nativeElement.querySelector('.gym-icon') as HTMLElement).style.color).toBe(
      'rgb(145, 154, 162)',
    );
  });

  it('llena la barra al 100% cuando los confirmados superan el máximo', () => {
    create({ confirmedCount: 25 });

    const fill = fixture.nativeElement.querySelector('.progress-fill') as HTMLElement;
    expect(fill.style.width).toBe('100%');
    const track = fixture.nativeElement.querySelector('.progress-track') as HTMLElement;
    expect(track.getAttribute('aria-valuenow')).toBe('25');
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

  it('muestra el badge Osc abreviado y oculta Shiny/clima cuando no aplican', () => {
    create();

    expect(fixture.nativeElement.textContent).toContain('Osc');
    expect(fixture.nativeElement.textContent).not.toContain('Oscuro');
    expect(fixture.nativeElement.querySelector('.badge-shiny')).toBeNull();
    expect(fixture.nativeElement.querySelector('.badge-weather')).toBeNull();
  });

  it('muestra los badges Shiny y de clima solo con icono y texto accesible', () => {
    create({ bossShiny: true, weatherBoosted: true });

    const shiny = fixture.nativeElement.querySelector('.badge-shiny') as HTMLElement;
    expect(shiny.textContent?.trim()).toBe('✨');
    expect(shiny.getAttribute('aria-label')).toBe('Shiny');
    const weather = fixture.nativeElement.querySelector('.badge-weather') as HTMLElement;
    expect(weather.textContent?.trim()).toBe('');
    expect(weather.getAttribute('aria-label')).toBe('Potenciado por el clima');
    expect(weather.querySelector('.badge-icon')).not.toBeNull();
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

  it('el clic en el cuerpo de la tarjeta no emite openMap (la tarjeta no es interactiva)', () => {
    create();
    const emitted: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => emitted.push(r));

    (fixture.nativeElement.querySelector('.raid-card') as HTMLElement).click();

    expect(emitted).toEqual([]);
  });

  it('el botón "Ver mapa" emite openMap con la raid y su etiqueta accesible', () => {
    create();
    const emitted: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => emitted.push(r));

    const button = fixture.nativeElement.querySelector('.map-button') as HTMLButtonElement;
    expect(button.getAttribute('aria-label')).toBe('Ver mapa');
    button.click();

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

  it('el clic en eliminar no abre el modal de mapa (la tarjeta ya no es clicable)', () => {
    // Contrato actualizado por frontend-accessibility-fixes: la tarjeta ya no
    // tiene handler de clic, así que ninguna acción del pie puede abrir el
    // modal de forma incidental; solo el botón "Ver mapa" lo abre.
    create({ canDelete: true });
    const opened: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => opened.push(r));

    (fixture.nativeElement.querySelector('.delete-button') as HTMLButtonElement).click();

    expect(opened.length).toBe(0);
  });

  it('refleja el estado confirmado del botón solo con icono', () => {
    create({ confirmedByMe: true, confirmedCount: 3 });

    const button = fixture.nativeElement.querySelector('.confirm-button') as HTMLButtonElement;
    expect(button.textContent).not.toContain('Quitar confirmación');
    expect(button.getAttribute('aria-label')).toBe('Quitar confirmación');
    expect(button.getAttribute('aria-pressed')).toBe('true');
    expect(button.classList.contains('confirmed')).toBeTruthy();
  });

  it('copia el texto formateado de la raid y muestra un aviso', () => {
    create();

    (fixture.nativeElement.querySelector('.copy-button') as HTMLButtonElement).click();

    expect(clipboardCopy).toHaveBeenCalledTimes(1);
    expect(clipboardCopy).toHaveBeenCalledWith(
      '*RAID POKEMON GO BARRANCABERMEJA*\nNivel: Nivel 5\nJefe: Mewtwo oscuro\nLugar: Av. Siempreviva 742\nGimnasio: Gimnasio Norte 💛\nHora: 3:30 PM\nCoordenadas: 7.06, -73.85\nRonda: 1\nConfirmados: 2\nConfirma tu asistencia',
    );
    expect(snackBarOpen).toHaveBeenCalled();
  });

  it('avisa de error cuando la escritura al portapapeles falla', () => {
    clipboardCopy.mockReturnValue(false);
    create();

    (fixture.nativeElement.querySelector('.copy-button') as HTMLButtonElement).click();

    expect(clipboardCopy).toHaveBeenCalledTimes(1);
    expect(snackBarOpen).toHaveBeenCalledWith('No se pudo copiar al portapapeles', 'Cerrar', {
      duration: 5000,
    });
  });

  it('copia sin línea de nivel cuando la raid no trae nivel', () => {
    create({ level: null });

    (fixture.nativeElement.querySelector('.copy-button') as HTMLButtonElement).click();

    const copied = clipboardCopy.mock.lastCall![0] as string;
    expect(copied).not.toContain('Nivel:');
    expect(copied).toContain('Jefe: Mewtwo oscuro');
  });

  it('no abre el modal de mapa al copiar', () => {
    create();
    const opened: Raid[] = [];
    fixture.componentInstance.openMap.subscribe((r) => opened.push(r));

    (fixture.nativeElement.querySelector('.copy-button') as HTMLButtonElement).click();

    expect(opened.length).toBe(0);
  });

  // --- distancia del filtro de cercanía (change add-geolocation-distance-filter) ---

  it('muestra la distancia con 1 decimal cuando el filtro de cercanía está activo', () => {
    create({ distanceKm: 3.24 });

    expect(fixture.nativeElement.querySelector('.meta-distance')?.textContent).toContain('3,2 km');
  });

  it('no muestra distancia cuando la respuesta no trae distanceKm', () => {
    create();

    expect(fixture.nativeElement.querySelector('.meta-distance')).toBeNull();
  });

  it('no muestra distancia cuando distanceKm es null', () => {
    create({ distanceKm: null });

    expect(fixture.nativeElement.querySelector('.meta-distance')).toBeNull();
  });

  // --- Modo público y botón Compartir (change add-public-raid-share-view) ---

  it('en modo público oculta confirmar y ver mapa, y conserva copiar y compartir', () => {
    create({ canDelete: true });
    fixture.componentRef.setInput('publicMode', true);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.confirm-button')).toBeNull();
    expect(fixture.nativeElement.querySelector('.map-button')).toBeNull();
    expect(fixture.nativeElement.querySelector('.copy-button')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.share-button')).not.toBeNull();
  });

  it('muestra confirmar y ver mapa fuera del modo público', () => {
    create();

    expect(fixture.nativeElement.querySelector('.confirm-button')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.map-button')).not.toBeNull();
  });

  it('comparte la URL pública con la Web Share API cuando está disponible', async () => {
    const share = vi.fn().mockResolvedValue(undefined);
    vi.stubGlobal('navigator', { ...navigator, share });
    create();

    (fixture.nativeElement.querySelector('.share-button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(share).toHaveBeenCalledWith({
      title: 'Raid Mewtwo',
      url: `${environment.backendUrl}/r/raid-1`,
    });
    expect(clipboardCopy).not.toHaveBeenCalled();
    vi.unstubAllGlobals();
  });

  it('cancelar el menú compartido no copia ni avisa', async () => {
    const abort = new DOMException('cancelado', 'AbortError');
    vi.stubGlobal('navigator', { ...navigator, share: vi.fn().mockRejectedValue(abort) });
    create();

    (fixture.nativeElement.querySelector('.share-button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(clipboardCopy).not.toHaveBeenCalled();
    expect(snackBarOpen).not.toHaveBeenCalled();
    vi.unstubAllGlobals();
  });

  it('sin Web Share API copia la URL pública al portapapeles', async () => {
    vi.stubGlobal('navigator', { ...navigator, share: undefined });
    create();

    (fixture.nativeElement.querySelector('.share-button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(clipboardCopy).toHaveBeenCalledWith(`${environment.backendUrl}/r/raid-1`);
    expect(snackBarOpen).toHaveBeenCalledWith('Enlace de la raid copiado', 'Cerrar', {
      duration: 5000,
    });
    vi.unstubAllGlobals();
  });

  it('avisa si copiar el enlace falla', async () => {
    clipboardCopy.mockReturnValue(false);
    vi.stubGlobal('navigator', { ...navigator, share: undefined });
    create();

    (fixture.nativeElement.querySelector('.share-button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(snackBarOpen).toHaveBeenCalledWith('No se pudo copiar el enlace', 'Cerrar', {
      duration: 5000,
    });
    vi.unstubAllGlobals();
  });
});
