import { Component, computed, inject, signal } from '@angular/core';
import { ɵbypassSanitizationTrustResourceUrl } from '@angular/core';
import { FormBuilder, FormGroup, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatOptionModule } from '@angular/material/core';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';

import { Gym } from '../../models/gym';
import { Nivel } from '../../models/nivel';
import { Pokemon } from '../../models/pokemon';
import { GymColor, RaidFormData } from '../../models/raid-form';
import { GymSelectionService } from '../../service/gym-selection.service';
import { NivelesService } from '../../service/niveles.service';
import { FormatService } from '../../service/format.service';
import { PokemonSearchComponent } from '../pokemon-search/pokemon-search.component';

/**
 * Formulario de la raid: muestra el gimnasio seleccionado con su mapa, permite
 * rellenar los datos de la incursión, generar el texto formateado y copiarlo.
 */
@Component({
  selector: 'app-gym',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatCheckboxModule,
    MatFormFieldModule,
    MatInputModule,
    MatOptionModule,
    MatSelectModule,
    PokemonSearchComponent,
  ],
  template: `
    <div class="gym-page">
      <div class="gym-summary">
        <h1>{{ gym()?.name }}</h1>
        <p class="address">{{ gym()?.address }}</p>
        <p class="city">{{ gym()?.city }}</p>
        <button mat-button (click)="goBack()">← Volver</button>
      </div>

      <div class="map">
        <iframe
          [src]="mapUrl()"
          width="100%"
          height="300"
          frameborder="0"
          loading="lazy"
          title="Mapa del gimnasio"
        ></iframe>
      </div>

      <form [formGroup]="form" class="raid-form">
        <app-pokemon-search (selectedPokemon)="onPokemonSelected($event)"></app-pokemon-search>

        <div class="boss">
          @if (pokemon()) {
            <img [src]="bossSprite()" [alt]="pokemonName()" />
            <div>
              <h3>{{ pokemonName() }}</h3>
              <div class="boss-toggles">
                <mat-checkbox [formControl]="bossShinyControl">Shiny</mat-checkbox>
                <mat-checkbox [formControl]="bossOscuroControl">Oscuro</mat-checkbox>
              </div>
            </div>
          } @else {
            <p class="boss-empty">Selecciona un jefe de incursión.</p>
          }
        </div>

        <div class="form-grid">
          <mat-form-field>
            <label matFormFieldLabel>Nivel</label>
            <mat-select [formControl]="levelIdControl" required>
              @for (nivel of niveles(); track nivel.id) {
                <mat-option [value]="nivel.id">
                  {{ nivel.nivel }} - {{ nivel.descripcion }}
                </mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field>
            <label matFormFieldLabel>Color del gimnasio</label>
            <mat-select [formControl]="gymColorControl" required>
              <mat-option value="yellow">💛 Amarillo</mat-option>
              <mat-option value="blue">💙 Azul</mat-option>
              <mat-option value="red">❤ Rojo</mat-option>
              <mat-option value="white">🤍 Blanco</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field>
            <label matFormFieldLabel>Clima</label>
            <input matInput [formControl]="weatherControl" placeholder="Soleado, lluvia..." />
          </mat-form-field>

          <mat-form-field>
            <label matFormFieldLabel>Ronda</label>
            <input matInput type="number" min="0" [formControl]="roundControl" placeholder="0" />
          </mat-form-field>

          <mat-form-field>
            <label matFormFieldLabel>Hora</label>
            <input matInput type="time" [formControl]="timeControl" required />
          </mat-form-field>

          <mat-form-field>
            <label matFormFieldLabel>Cantidad confirmados</label>
            <input matInput type="number" min="0" [formControl]="confirmedControl" placeholder="0" />
          </mat-form-field>

          <mat-checkbox [formControl]="mapUrlControl">URL mapa</mat-checkbox>
        </div>

        <div class="form-actions">
          <button mat-button type="submit" (click)="generate()" [disabled]="!form.valid">Generar formato</button>
        </div>
      </form>

      @if (generatedText()) {
        <div class="generated">
          <h2>Texto generado</h2>
          <pre>{{ generatedText() }}</pre>
        </div>
      }
    </div>
  `,
  styles: [`
    .gym-page {
      max-width: 800px;
      margin: 0 auto;
      padding: 20px;
    }
    .gym-summary {
      margin-bottom: 16px;
    }
    .gym-summary h1 {
      margin: 0 0 4px;
    }
    .gym-summary p {
      margin: 2px 0;
    }
    .map {
      margin-bottom: 20px;
      border-radius: 8px;
      overflow: hidden;
    }
    .map iframe {
      display: block;
    }
    .boss {
      display: flex;
      align-items: center;
      gap: 16px;
      margin-bottom: 16px;
    }
    .boss img {
      width: 80px;
      height: 80px;
      object-fit: contain;
    }
    .boss h3 {
      margin: 0 0 8px;
    }
    .boss-toggles {
      display: flex;
      gap: 16px;
    }
    .boss-empty {
      opacity: 0.7;
    }
    .form-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }
    .form-actions {
      display: flex;
      justify-content: flex-start;
    }
    .generated {
      margin-top: 20px;
    }
    .generated pre {
      background: var(--mat-sys-surface);
      border: 1px solid var(--mat-sys-outline);
      border-radius: 8px;
      padding: 16px;
      white-space: pre-wrap;
      overflow-x: auto;
    }
  `],
})
export class GymComponent {
  fb = inject(FormBuilder);
  gymSelection = inject(GymSelectionService);
  nivelesService = inject(NivelesService);
  formatService = inject(FormatService);
  clipboard = inject(Clipboard);
  router = inject(Router);
  snackBar = inject(MatSnackBar);

  bossIdControl = new FormControl(0);
  bossNameControl = new FormControl('', [Validators.required]);
  bossShinyControl = new FormControl(false);
  bossOscuroControl = new FormControl(false);
  levelIdControl = new FormControl(0, [Validators.required]);
  gymColorControl = new FormControl('', [Validators.required]);
  weatherControl = new FormControl('');
  roundControl = new FormControl(0);
  mapUrlControl = new FormControl(false);
  timeControl = new FormControl('', [Validators.required]);
  confirmedControl = new FormControl(0);

  form = this.fb.group({
    bossId: this.bossIdControl,
    bossName: this.bossNameControl,
    bossShiny: this.bossShinyControl,
    bossOscuro: this.bossOscuroControl,
    levelId: this.levelIdControl,
    gymColor: this.gymColorControl,
    weather: this.weatherControl,
    round: this.roundControl,
    mapUrl: this.mapUrlControl,
    time: this.timeControl,
    confirmed: this.confirmedControl,
  });

  gym = signal<Gym | null>(null);
  niveles = signal<Nivel[]>([]);
  pokemon = signal<Pokemon | null>(null);
  generatedText = signal('');

  /** URL del mapa centrado en las coordenadas del gimnasio. */
  mapUrl = computed(() => {
    const gym = this.gym();
    if (!gym) {
      return '';
    }
    return ɵbypassSanitizationTrustResourceUrl(
      `https://www.openstreetmap.org/?mlat=${gym.coordinates.latitude}&mllon=${gym.coordinates.longitude}&zoom=15`);
  });

  /** Nombre del jefe seleccionado (null-safe para el template). */
  pokemonName = computed(() => this.pokemon()?.name ?? '');

  /** Sprite del jefe: shiny si el toggler está activo, normal en caso contrario. */
  bossSprite = computed(() => {
    const p = this.pokemon();
    if (!p) {
      return '';
    }
    return ɵbypassSanitizationTrustResourceUrl(
      this.bossShinyControl.value ? p.sprites.front_shiny : p.sprites.front_default);
  });

  constructor() {
    const gym = this.gymSelection.selectedGym();
    this.gym.set(gym);
    this.loadNiveles();
  }

  private loadNiveles(): void {
    this.nivelesService.getNiveles().subscribe({
      next: (niveles) => {
        this.niveles.set(niveles);
        this.prefillLevel();
      },
      error: (e) => {
        this.niveles.set([]);
      },
    });
  }

  /**
   * Precarga el nivel a partir del `raidLevel` del gimnasio (ver decisión D8).
   */
  private prefillLevel(): void {
    const gym = this.gym();
    if (!gym) {
      return;
    }
    const nivel = this.niveles().find((n) => n.nivel === gym.raidLevel);
    if (nivel) {
      this.levelIdControl.setValue(nivel.id);
    }
  }

  onPokemonSelected(pokemon: Pokemon | null): void {
    this.pokemon.set(pokemon);
    if (pokemon) {
      this.bossIdControl.setValue(pokemon.id);
      this.bossNameControl.setValue(pokemon.name);
    } else {
      this.bossIdControl.setValue(0);
      this.bossNameControl.setValue('');
    }
  }

  /**
   * Genera el texto formateado, lo copia al portapapeles y muestra un aviso.
   */
  generate(): void {
    const gym = this.gym();
    if (!gym || !this.form.valid) {
      return;
    }
    const nivel = this.niveles().find((n) => n.id === this.levelIdControl.value);
    if (!nivel) {
      return;
    }

    const data: RaidFormData = {
      bossId: this.bossIdControl.value ?? 0,
      bossName: this.bossNameControl.value ?? '',
      bossShiny: this.bossShinyControl.value ?? false,
      bossOscuro: this.bossOscuroControl.value ?? false,
      levelId: this.levelIdControl.value ?? 0,
      gymColor: this.gymColorControl.value as GymColor,
      weather: this.weatherControl.value ?? '',
      round: Number(this.roundControl.value || 0),
      mapUrl: this.mapUrlControl.value ?? false,
      time: this.timeControl.value ?? '',
      confirmed: Number(this.confirmedControl.value || 0),
    };

    const text = this.formatService.buildFormat(data, gym, nivel);
    this.generatedText.set(text);
    this.clipboard.copy(text);
    this.snackBar.open('Texto copiado al portapapeles');
  }

  goBack(): void {
    this.router.navigate(['/']);
  }
}
