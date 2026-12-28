import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';

import { CurrentUserService } from '@core/http/current-user.service';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';
import { ThemeService } from '@core/theme/theme.service';
import { environment } from '@env/environment';
import { HeaderComponent } from './header.component';

describe('HeaderComponent', () => {
  let offline: ReturnType<typeof signal<boolean>>;
  let isAdmin: ReturnType<typeof signal<boolean>>;
  let user: ReturnType<typeof signal<{ username: string; roles: string[] } | undefined>>;

  function createComponent(): {
    fixture: ComponentFixture<HeaderComponent>;
    element: HTMLElement;
  } {
    offline = signal(false);
    isAdmin = signal(false);
    user = signal(undefined);
    TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        {
          provide: ThemeService,
          useValue: {
            theme: signal<'light' | 'dark'>('dark'),
            toggle: vi.fn(),
          },
        },
        { provide: RaidRealtimeService, useValue: { isOffline: offline } },
        {
          provide: CurrentUserService,
          useValue: { isAdmin, user, username: () => user()?.username },
        },
      ],
    });
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

  /**
   * Abre el menú desplegable a partir de su disparador y devuelve el overlay.
   * El menú se monta en un contenedor de overlay fuera del componente y su
   * apertura viaja en un microtask del scheduler zoneless: se drena antes de
   * consultar el DOM.
   */
  async function openMenu(
    fixture: ComponentFixture<HeaderComponent>,
    element: HTMLElement,
    triggerLabel: string,
  ): Promise<HTMLElement | null> {
    const trigger = element.querySelector<HTMLButtonElement>(`[aria-label="${triggerLabel}"]`);
    trigger?.click();
    // La apertura del overlay viaja en el scheduler zoneless: `whenStable` drena
    // las tareas pendientes antes de consultar el DOM.
    await fixture.whenStable();
    return document.querySelector<HTMLElement>('.mat-mdc-menu-content');
  }

  /** Ítem de menú abierto por su texto visible. */
  function menuItem(label: string): HTMLButtonElement | undefined {
    return Array.from(
      document.querySelectorAll<HTMLButtonElement>('.mat-mdc-menu-content button[mat-menu-item]'),
    ).find((button) => button.textContent?.includes(label));
  }

  /** Elimina los overlays del body para que el próximo test parta limpio. */
  function cleanupOverlays(): void {
    document.querySelectorAll('.cdk-overlay-container').forEach((node) => node.remove());
  }

  afterEach(() => {
    cleanupOverlays();
  });

  it('la marca es un enlace enfocable con etiqueta accesible hacia el inicio', () => {
    const { element } = createComponent();
    const brand = element.querySelector('a.brand') as HTMLAnchorElement;
    expect(brand).not.toBeNull();
    // Incluye el "RP" visible del logo (regla axe label-content-name-mismatch,
    // change frontend-review-followups).
    expect(brand.getAttribute('aria-label')).toBe('RP Raids PKMN — ir al inicio');
  });

  it('no muestra el indicador cuando la conexión está activa', () => {
    const { element } = createComponent();
    expect(element.querySelector('.connection-offline')).toBeNull();
  });

  it('muestra el indicador wifi_off cuando el stream cae', () => {
    const { fixture, element } = createComponent();

    offline.set(true);
    fixture.detectChanges();

    const indicator = element.querySelector('.connection-offline');
    expect(indicator).not.toBeNull();
    expect(indicator?.querySelector('mat-icon')?.textContent?.trim()).toBe('wifi_off');
    expect(indicator?.getAttribute('role')).toBe('status');
  });

  it('el indicador desaparece al restablecerse la conexión', () => {
    const { fixture, element } = createComponent();

    offline.set(true);
    fixture.detectChanges();
    expect(element.querySelector('.connection-offline')).not.toBeNull();

    offline.set(false);
    fixture.detectChanges();
    expect(element.querySelector('.connection-offline')).toBeNull();
  });

  it('«Raids convocadas» aparece junto a «Inicio» en la navegación principal', () => {
    const { element } = createComponent();
    const home = element.querySelector('[aria-label="Inicio"]');
    const raids = element.querySelector('[aria-label="Raids convocadas"]');
    expect(home).not.toBeNull();
    expect(raids).not.toBeNull();
    // En el orden del DOM, raids va inmediatamente después de inicio.
    expect(home!.compareDocumentPosition(raids!) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('no muestra el submenú de gimnasios sin sesión', () => {
    const { element } = createComponent();
    expect(element.querySelector('[aria-label="Gimnasios"]')).toBeNull();
    expect(element.querySelector('[aria-label="Crear gimnasio"]')).toBeNull();
    expect(element.querySelector('[aria-label="Mis gimnasios"]')).toBeNull();
  });

  it('el disparador de gimnasios abre el submenú con crear y listar propios', async () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    const trigger = element.querySelector('[aria-label="Gimnasios"]');
    expect(trigger).not.toBeNull();

    const overlay = await openMenu(fixture, element, 'Gimnasios');
    expect(overlay?.textContent).toContain('Crear gimnasio');
    expect(overlay?.textContent).toContain('Mis gimnasios');
  });

  it('las opciones del submenú de gimnasios apuntan a sus rutas', async () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    await openMenu(fixture, element, 'Gimnasios');
    const create = menuItem('Crear gimnasio');

    // El ítem es un botón con `routerLink`: se verifica el destino del enlace
    // en vez de espiar `Router.navigate`, que el directive no invoca.
    expect(create?.getAttribute('routerlink')).toBe('/nuevo');
  });

  it('no muestra la entrada de administración sin rol admin', () => {
    const { element } = createComponent();
    expect(element.querySelector('[aria-label="Administrar gimnasios"]')).toBeNull();
  });

  it('muestra la entrada de administración con rol admin', () => {
    const { fixture, element } = createComponent();
    isAdmin.set(true);
    fixture.detectChanges();
    expect(element.querySelector('[aria-label="Administrar gimnasios"]')).not.toBeNull();
  });

  it('no muestra el avatar ni el submenú de usuario sin sesión', () => {
    const { element } = createComponent();
    expect(element.querySelector('.avatar-button')).toBeNull();
    expect(element.querySelector('[aria-label="Cerrar sesión"]')).toBeNull();
  });

  it('el avatar muestra la inicial en mayúscula del usuario', () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    const avatar = element.querySelector('.avatar');
    expect(avatar).not.toBeNull();
    expect(avatar?.textContent?.trim()).toBe('A');
    expect(element.querySelector('.avatar-button')?.getAttribute('aria-label')).toBe(
      'Cuenta de ana',
    );
  });

  it('el submenú del avatar ofrece actualizar perfil y cerrar sesión en ese orden', async () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    const overlay = await openMenu(fixture, element, 'Cuenta de ana');
    const labels = Array.from(overlay?.querySelectorAll('.mat-mdc-menu-item-text') ?? []).map(
      (span) => span.textContent,
    );
    expect(labels).toEqual(['Actualizar perfil', 'Cerrar sesión']);
  });

  it('«Actualizar perfil» del submenú del avatar navega a /perfil', async () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    await openMenu(fixture, element, 'Cuenta de ana');
    const item = menuItem('Actualizar perfil');

    expect(item?.getAttribute('routerlink')).toBe('/perfil');
  });

  it('«Cerrar sesión» del submenú del avatar crea y envía el POST al backend', async () => {
    // El logout crea un formulario oculto con `document.createElement('form')` y
    // lo envía; en jsdom el `submit()` nativo lanza «not implemented», así que se
    // captura el elemento antes de que se elimine del DOM.
    const realCreate = document.createElement.bind(document);
    const forms: HTMLFormElement[] = [];
    vi.spyOn(document, 'createElement').mockImplementation(((tag: string) => {
      const element = realCreate(tag);
      if (tag === 'form') {
        forms.push(element as HTMLFormElement);
      }
      return element;
    }) as typeof document.createElement);

    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();

    await openMenu(fixture, element, 'Cuenta de ana');
    menuItem('Cerrar sesión')?.click();

    const form = forms.at(-1);
    expect(form).toBeDefined();
    expect(form?.method).toBe('post');
    expect(form?.action).toBe(`${environment.backendUrl}/logout`);
    expect(form?.style.display).toBe('none');
    vi.restoreAllMocks();
  });
});
