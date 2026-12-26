import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';

import type { Gym, GymStatus } from '@features/gyms/models/gym';
import { GymsService } from '@features/gyms/gyms.service';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';

/**
 * Panel de administración de gimnasios (rol `admin`): lista filtrada por
 * estado, cambio de estado y edición reutilizando el formulario de creación
 * prellenado vía `?edit=<id>` (change gym-moderation-frontend).
 */
@Component({
  selector: 'app-admin-gyms',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatSelectModule,
    ListStateComponent,
  ],
  templateUrl: './admin-gyms.component.html',
  styleUrl: './admin-gyms.component.scss',
})
export class AdminGymsComponent {
  private readonly gymsService = inject(GymsService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly statusFilter = signal<GymStatus | undefined>(undefined);
  readonly gyms = httpResource<Gym[]>(() => this.gymsService.adminGymsRequest(this.statusFilter()));

  async changeStatus(gym: Gym, status: GymStatus): Promise<void> {
    try {
      await firstValueFrom(this.gymsService.changeStatus(gym.id, status));
      this.gyms.reload();
      this.snackBar.open(`Gimnasio ${status.toLowerCase()}`, 'Cerrar', { duration: 4000 });
    } catch {
      this.snackBar.open('No se pudo cambiar el estado', 'Cerrar', { duration: 6000 });
    }
  }

  edit(gym: Gym): void {
    void this.router.navigate(['/nuevo'], { queryParams: { edit: gym.id } });
  }
}
