import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';

import { RaidRealtimeService } from '../../service/raid-realtime.service';
import { ThemeService } from '../../service/theme.service';
import { HeaderComponent } from './header.component';

describe('HeaderComponent', () => {
  let offline: ReturnType<typeof signal<boolean>>;

  function createComponent(): {
    fixture: ComponentFixture<HeaderComponent>;
    element: HTMLElement;
  } {
    offline = signal(false);
    TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        {
          provide: ThemeService,
          useValue: {
            theme: signal<'light' | 'dark'>('dark'),
            toggle: jasmine.createSpy('toggle'),
          },
        },
        { provide: RaidRealtimeService, useValue: { isOffline: offline } },
      ],
    });
    const fixture = TestBed.createComponent(HeaderComponent);
    fixture.detectChanges();
    return { fixture, element: fixture.nativeElement as HTMLElement };
  }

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
});
