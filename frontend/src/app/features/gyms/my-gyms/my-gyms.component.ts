import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { RouterLink } from '@angular/router';

import type { Gym } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';

/** Vista "Mis gyms": gimnasios creados por el usuario, con su estado. */
@Component({
  selector: 'app-my-gyms',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatCardModule, RouterLink, ListStateComponent],
  templateUrl: './my-gyms.component.html',
  styleUrl: './my-gyms.component.scss',
})
export class MyGymsComponent {
  private readonly gymsService = inject(GymsService);

  readonly gyms = httpResource<Gym[]>(() => this.gymsService.myGymsRequest());
}
