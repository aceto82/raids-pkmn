import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';

import { HeaderComponent } from './component/header/header.component';
import { RaidRealtimeService } from './service/raid-realtime.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, HeaderComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-header></app-header>
    <main class="app-main">
      <router-outlet></router-outlet>
    </main>
  `,
})
export class AppComponent {
  constructor() {
    // La conexión SSE de raids vive a nivel de app: permite notificar raids
    // nuevas desde cualquier pantalla (change add-raid-persistence-and-realtime).
    inject(RaidRealtimeService);
  }
}
