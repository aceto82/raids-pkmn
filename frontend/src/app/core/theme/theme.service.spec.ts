import { TestBed } from '@angular/core/testing';

import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let service: ThemeService;

  /** Mockea `prefers-color-scheme` e inyecta una instancia fresca del servicio. */
  const injectWithPreference = (prefersDark: boolean): ThemeService => {
    vi.spyOn(window, 'matchMedia').mockImplementation(
      () => ({ matches: prefersDark }) as MediaQueryList,
    );
    TestBed.configureTestingModule({});
    return TestBed.inject(ThemeService);
  };

  afterEach(() => {
    // El servicio muta el documento real: se limpia para no arrastrar estado entre specs.
    document.documentElement.removeAttribute('data-theme');
    document.documentElement.style.colorScheme = '';
  });

  it('arranca en tema oscuro cuando el sistema lo prefiere', () => {
    service = injectWithPreference(true);

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
  });

  it('arranca en tema claro cuando el sistema no lo prefiere', () => {
    service = injectWithPreference(false);

    expect(service.theme()).toBe('light');
    expect(document.documentElement.style.colorScheme).toBe('light');
  });

  it('consulta la preferencia `prefers-color-scheme: dark`', () => {
    injectWithPreference(false);

    expect(window.matchMedia).toHaveBeenCalledWith('(prefers-color-scheme: dark)');
  });

  it('toggle alterna el tema y lo reaplica al documento', () => {
    service = injectWithPreference(false);

    service.toggle();
    expect(service.theme()).toBe('dark');
    expect(document.documentElement.style.colorScheme).toBe('dark');

    service.toggle();
    expect(service.theme()).toBe('light');
    expect(document.documentElement.style.colorScheme).toBe('light');
  });

  it('set fuerza un tema concreto y actualiza el atributo data-theme', () => {
    service = injectWithPreference(false);

    service.set('dark');

    expect(service.theme()).toBe('dark');
    expect(document.documentElement.getAttribute('data-theme')).toBe('dark');
  });
});
