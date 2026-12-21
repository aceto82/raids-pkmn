import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { AppComponent } from './app.component';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';

describe('AppComponent', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        // La conexión SSE vive a nivel de app: se mockea para no abrir EventSource.
        // El header lee `isOffline` para su indicador de conexión.
        { provide: RaidRealtimeService, useValue: { isOffline: signal(false) } },
        provideRouter([]),
      ],
    });
  });

  it('renderiza el header y el router-outlet dentro de main', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-header')).not.toBeNull();
    expect(element.querySelector('main.app-main > router-outlet')).not.toBeNull();
  });
});
