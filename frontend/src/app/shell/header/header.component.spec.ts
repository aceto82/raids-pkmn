import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';

import { CurrentUserService } from '@core/http/current-user.service';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';
import { ThemeService } from '@core/theme/theme.service';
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
        { provide: CurrentUserService, useValue: { isAdmin, user } },
      ],
    });
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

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

  it('no muestra las entradas de gimnasios sin sesión', () => {
    const { element } = createComponent();
    expect(element.querySelector('[aria-label="Crear gimnasio"]')).toBeNull();
    expect(element.querySelector('[aria-label="Mis gimnasios"]')).toBeNull();
  });

  it('muestra las entradas de creación y mis gimnasios con sesión', () => {
    const { fixture, element } = createComponent();
    user.set({ username: 'ana', roles: ['user'] });
    fixture.detectChanges();
    expect(element.querySelector('[aria-label="Crear gimnasio"]')).not.toBeNull();
    expect(element.querySelector('[aria-label="Mis gimnasios"]')).not.toBeNull();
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
});
