import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { Gym } from '../../models/gym';
import { GymsService } from '../../service/gyms.service';
import { GymSelectionService } from '../../service/gym-selection.service';

/**
 * Página inicial: lista los gimnasios, permite buscarlos por nombre o dirección y
 * seleccionar uno para pasar al formulario de la raid.
 */
@Component({
  selector: 'app-gyms',
  standalone: true,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  template: `
    <div class="gyms-page">
      <h1>Gimnasios</h1>

      <mat-form-field>
        <label matFormFieldLabel for="gym-search">Buscar gimnasio</label>
        <input
          matInput
          id="gym-search"
          [value]="search()"
          (input)="onSearchInput($event)"
          placeholder="Nombre o dirección"
        />
      </mat-form-field>

      @if (loading()) {
        <div class="state">
          <mat-spinner diameter="40" class="spinner"></mat-spinner>
        </div>
      } @else if (error()) {
        <div class="state error">
          <p>No se pudo cargar la lista de gimnasios.</p>
        </div>
      } @else if (filteredGyms().length === 0) {
        <div class="state empty">
          @if (search()) {
            <p>No hay gimnasios que coincidan con «{{ search() }}».</p>
          } @else {
            <p>No hay gimnasios disponibles.</p>
          }
        </div>
      } @else {
        @for (gym of filteredGyms(); track gym.id) {
          <mat-card class="gym-card">
            <div class="gym-body">
              <div class="gym-info">
                <h2>{{ gym.name }}</h2>
                <p class="address">{{ gym.address }}</p>
                <p class="city">{{ gym.city }}</p>
                <p class="coords">Coordenadas: {{ gym.coordinates.latitude }}, {{ gym.coordinates.longitude }}</p>
              </div>
              <div class="gym-actions">
                <button mat-button (click)="select(gym)">Seleccionar</button>
                <button mat-button (click)="copyCoordinates(gym)">Copiar coords</button>
              </div>
            </div>
          </mat-card>
        }
      }
    </div>
  `,
  styles: [`
    .gyms-page {
      max-width: 800px;
      margin: 0 auto;
      padding: 20px;
    }
    .gym-card {
      margin-bottom: 16px;
    }
    .gym-body {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 16px;
    }
    .gym-info h2 {
      margin: 0 0 4px;
      font-size: 1.1rem;
    }
    .gym-info p {
      margin: 2px 0;
    }
    .coords {
      font-size: 0.85rem;
      opacity: 0.8;
    }
    .gym-actions {
      display: flex;
      flex-direction: column;
      gap: 8px;
      align-items: flex-end;
    }
    .state {
      display: flex;
      justify-content: center;
      padding: 40px 0;
    }
    .state.error,
    .state.empty {
      color: var(--mat-sys-on-surface);
      opacity: 0.8;
    }
    .spinner {
      color: var(--mat-sys-primary);
    }
  `],
})
export class GymsComponent {
  gymsService = inject(GymsService);
  gymSelection = inject(GymSelectionService);
  router = inject(Router);
  clipboard = inject(Clipboard);

  loading = signal(true);
  error = signal(false);
  gyms = signal<Gym[]>([]);
  search = signal('');

  /** Gimnasios filtrados por nombre o dirección (sin distinguir mayúsculas). */
  filteredGyms = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) {
      return this.gyms();
    }
    return this.gyms().filter((g) =>
      g.name.toLowerCase().includes(term) || g.address.toLowerCase().includes(term),
    );
  });

  constructor() {
    this.loadGyms();
  }

  onSearchInput(event: Event): void {
    this.search.set((event.target as HTMLInputElement).value);
  }

  private loadGyms(): void {
    this.gymsService.listGyms(0, 100).subscribe({
      next: (page) => {
        this.gyms.set(page.content);
        this.loading.set(false);
      },
      error: () => {
        this.error.set(true);
        this.loading.set(false);
      },
    });
  }

  /**
   * Selecciona un gimnasio: lo guarda en el estado compartido y navega al formulario.
   */
  select(gym: Gym): void {
    this.gymSelection.select(gym);
    this.router.navigate(['/formato']);
  }

  /**
   * Copia las coordenadas del gimnasio al portapapeles.
   */
  copyCoordinates(gym: Gym): void {
    const text = `${gym.coordinates.latitude}, ${gym.coordinates.longitude}`;
    this.clipboard.copy(text);
  }
}
