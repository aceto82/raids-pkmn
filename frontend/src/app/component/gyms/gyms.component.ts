import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatRippleModule } from '@angular/material/core';
import { MatIconModule } from '@angular/material/icon';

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
    MatRippleModule,
    MatIconModule,
  ],
  template: `
    <div class="gyms-page">
      <header class="page-header">
        <h1>Gimnasios</h1>
        <p class="page-subtitle">Selecciona un gimnasio para crear el texto de la raid.</p>
      </header>

      <mat-form-field class="search-field" appearance="outline">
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
          <mat-icon class="state-icon" aria-hidden="true">cloud_off</mat-icon>
          <p>No se pudo cargar la lista de gimnasios.</p>
        </div>
      } @else if (filteredGyms().length === 0) {
        <div class="state empty">
          <mat-icon class="state-icon" aria-hidden="true">search_off</mat-icon>
          @if (search()) {
            <p>No hay gimnasios que coincidan con «{{ search() }}».</p>
          } @else {
            <p>No hay gimnasios disponibles.</p>
          }
        </div>
      } @else {
        <div class="gym-grid">
          @for (gym of filteredGyms(); track gym.id) {
            <mat-card matRipple class="gym-card" (click)="select(gym)">
              <div class="gym-accent" aria-hidden="true"></div>
              <div class="gym-body">
                <div class="gym-info">
                  <h2>{{ gym.name }}</h2>
                  <p class="address">{{ gym.address }}</p>
                  <p class="city">{{ gym.city }}</p>
                  <p class="coords">Coordenadas: {{ gym.coordinates.latitude }}, {{ gym.coordinates.longitude }}</p>
                </div>
                <div class="gym-actions">
                  <button mat-stroked-button (click)="select(gym); $event.stopPropagation()">Seleccionar</button>
                  <button mat-button (click)="copyCoordinates(gym); $event.stopPropagation()">Copiar coords</button>
                </div>
              </div>
            </mat-card>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .gyms-page {
      max-width: var(--rp-page-max-width);
      margin: 0 auto;
      padding: var(--rp-page-padding);
    }
    .page-header {
      margin-bottom: 20px;
    }
    .page-header h1 {
      margin: 0 0 4px;
      font-size: 1.75rem;
      font-weight: 700;
      letter-spacing: 0.2px;
    }
    .page-subtitle {
      margin: 0;
      opacity: 0.75;
      font-size: 0.95rem;
    }
    .search-field {
      width: 100%;
      margin-bottom: 20px;
    }

    /* Grid responsivo: 1 columna en móvil, 2 en escritorio (D2). */
    .gym-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
      gap: 16px;
    }

    .gym-card {
      position: relative;
      cursor: pointer;
      border-radius: var(--rp-radius-md);
      /* Superficie semitransparente del lenguaje fractal (ambos temas). */
      background: var(--rp-surface);
      border: 1px solid var(--rp-outline);
      box-shadow: var(--rp-elevation-1);
      transition:
        box-shadow var(--rp-transition-normal),
        transform var(--rp-transition-normal);
      overflow: hidden;
    }

    /* Indicador de acento neutral (D3): el modelo Gym no expone color de equipo. */
    .gym-accent {
      position: absolute;
      inset: 0 auto 0 0;
      width: 4px;
      background: var(--mat-sys-primary);
      border-radius: 0 4px 4px 0;
    }

    /* Hover: elevación + desplazamiento, solo en dispositivos con mouse. */
    @media (hover: hover) {
      .gym-card:hover {
        box-shadow: var(--rp-elevation-2);
        transform: translateY(-2px);
      }
    }

    /* Click: pulsación breve antes de ejecutar la acción. */
    .gym-card:active {
      transform: scale(0.99);
      box-shadow: var(--rp-elevation-1);
    }

    .gym-body {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 16px;
      padding: 4px;
    }
    .gym-info h2 {
      margin: 0 0 6px;
      font-size: 1.15rem;
      font-weight: 600;
    }
    .gym-info p {
      margin: 2px 0;
      font-size: 0.92rem;
    }
    .city {
      opacity: 0.85;
    }
    .coords {
      font-size: 0.82rem;
      opacity: 0.65;
      font-variant-numeric: tabular-nums;
    }
    .gym-actions {
      display: flex;
      flex-direction: column;
      gap: 8px;
      align-items: flex-end;
    }
    .gym-actions button {
      border-radius: var(--rp-radius-pill);
    }
    .state {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 12px;
      padding: 48px 0;
      text-align: center;
    }
    .state p {
      margin: 0;
    }
    .state-icon {
      font-size: 48px;
      width: 48px;
      height: 48px;
      opacity: 0.5;
    }
    .state.error .state-icon {
      color: var(--mat-sys-error);
      opacity: 0.8;
    }
    .state.error,
    .state.empty {
      color: var(--mat-sys-on-surface);
      opacity: 0.85;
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
