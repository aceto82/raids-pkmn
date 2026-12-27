import { TestBed } from '@angular/core/testing';

import { ThemeService } from './theme.service';

const STORAGE_KEY = 'raids-pkmn-theme';

/**
 * Fake de `prefers-color-scheme` que permite simular cambios del sistema:
 * `changeTo` muta `matches` y dispara el evento `change` a los listeners.
 */
const createSystemPreferenceMock = (initialMatches: boolean) => {
  const listeners = new Set<(event: MediaQueryListEvent) => void>();
  const mock = {
    matches: initialMatches,
    media: '(prefers-color-scheme: dark)',
    onchange: null,
    addEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
      listeners.add(listener);
    },
    removeEventListener: (_type: string, listener: (event: MediaQueryListEvent) => void) => {
      listeners.delete(listener);
    },
    dispatchEvent: () => true,
    changeTo: (matches: boolean): void => {
      mock.matches = matches;
      listeners.forEach((listener) => listener({ matches } as MediaQueryListEvent));
    },
  };
  return mock;
};

describe('ThemeService', () => {
  let service: ThemeService;

  /** Mockea `prefers-color-scheme` e inyecta una instancia fresca del servicio. */
  const injectWithPreference = (prefersDark: boolean) => {
    const systemPreference = createSystemPreferenceMock(prefersDark);
    vi.spyOn(window, 'matchMedia').mockReturnValue(systemPreference as unknown as MediaQueryList);
    TestBed.configureTestingModule({});
    service = TestBed.inject(ThemeService);
    return systemPreference;
  };

  /**
   * El tema se aplica al documento desde un `effect()`, que el scheduler zoneless
   * ejecuta en una tarea posterior: se cede el control para que corra antes de
   * asertar sobre el DOM.
   */
  const drainEffects = (): Promise<void> => new Promise((resolve) => setTimeout(resolve, 0));

  beforeEach(() => {
    localStorage.removeItem(STORAGE_KEY);
  });

  afterEach(() => {
    // El servicio muta el documento real y el almacenamiento: se limpia para no
    // arrastrar estado entre specs.
    document.documentElement.removeAttribute('data-theme');
    document.documentElement.style.colorScheme = '';
    localStorage.removeItem(STORAGE_KEY);
    vi.restoreAllMocks();
  });

  it('arranca en tema oscuro cuando el sistema lo prefiere', async () => {
    injectWithPreference(true);
    await drainEffects();

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
  });

  it('arranca en tema claro cuando el sistema no lo prefiere', async () => {
    injectWithPreference(false);
    await drainEffects();

    expect(service.theme()).toBe('light');
    expect(document.documentElement.style.colorScheme).toBe('light');
  });

  it('consulta la preferencia `prefers-color-scheme: dark`', () => {
    injectWithPreference(false);

    expect(window.matchMedia).toHaveBeenCalledWith('(prefers-color-scheme: dark)');
  });

  it('toggle alterna el tema, lo reaplica al documento y persiste la elección', async () => {
    injectWithPreference(false);

    service.toggle();
    await drainEffects();
    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');
    expect(localStorage.getItem(STORAGE_KEY)).toBe('dark');

    service.toggle();
    await drainEffects();
    expect(service.theme()).toBe('light');
    expect(document.documentElement.style.colorScheme).toBe('light');
    expect(localStorage.getItem(STORAGE_KEY)).toBe('light');
  });

  it('set fuerza un tema concreto, actualiza data-theme y lo persiste', async () => {
    injectWithPreference(false);

    service.set('dark');
    await drainEffects();

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
    expect(localStorage.getItem(STORAGE_KEY)).toBe('dark');
  });

  it('restaura la elección guardada por encima de la preferencia del sistema', async () => {
    localStorage.setItem(STORAGE_KEY, 'dark');
    injectWithPreference(false); // el sistema prefiere claro, la elección guardada es oscuro
    await drainEffects();

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');
  });

  it('un valor guardado inválido cae al comportamiento por defecto', async () => {
    localStorage.setItem(STORAGE_KEY, 'sepia');
    injectWithPreference(true);
    await drainEffects();

    expect(service.theme()).toBe('dark');
  });

  it('sigue funcionando en memoria cuando localStorage no está disponible', async () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('localStorage no disponible');
    });
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('localStorage no disponible');
    });
    injectWithPreference(true);
    await drainEffects();

    expect(service.theme()).toBe('dark');
    expect(() => service.toggle()).not.toThrow();
    await drainEffects();
    expect(service.theme()).toBe('light');
  });

  it('un cambio del sistema sin clave guardada sigue al sistema', async () => {
    const systemPreference = injectWithPreference(false);

    systemPreference.changeTo(true);
    await drainEffects();

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');
  });

  it('un cambio del sistema con clave guardada no pisa la elección', async () => {
    localStorage.setItem(STORAGE_KEY, 'light');
    const systemPreference = injectWithPreference(true); // sistema oscuro, elección guardada claro

    expect(service.theme()).toBe('light');

    systemPreference.changeTo(false);
    await drainEffects();
    expect(service.theme()).toBe('light');

    // Aun cuando el sistema pase a oscuro, la elección guardada se mantiene.
    systemPreference.changeTo(true);
    await drainEffects();
    expect(service.theme()).toBe('light');
  });
});
