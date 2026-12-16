import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { startWith } from 'rxjs';
import { ɵbypassSanitizationTrustResourceUrl } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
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
import { MatIconModule } from '@angular/material/icon';

import { Gym } from '../../models/gym';
import { Nivel } from '../../models/nivel';
import { Pokemon } from '../../models/pokemon';
import { GymColor, RaidFormData } from '../../models/raid-form';
import { GymSelectionService } from '../../service/gym-selection.service';
import { NivelesService } from '../../service/niveles.service';
import { FormatService } from '../../service/format.service';
import { PokemonSearchComponent } from '../pokemon-search/pokemon-search.component';

/**
 * Rechaza valores que no son un número finito (p. ej. texto pegado en un input
 * numérico). Los valores vacíos los cubren `required`/`min`, por eso se ignoran.
 */
function onlyNumeric(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  if (value === null || value === undefined || value === '') {
    return null;
  }
  return typeof value === 'number' && Number.isFinite(value) ? null : { notNumeric: true };
}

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
    MatIconModule,
  ],
  template: `
    <div class="gym-page">
      <div class="gym-summary">
        <h1>{{ gym()?.name }}</h1>
        <p class="address">{{ gym()?.address }}</p>
        <p class="city">{{ gym()?.city }}</p>
        <button mat-button (click)="goBack()">
          <mat-icon aria-hidden="true">arrow_back</mat-icon>
          Volver
        </button>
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
          @if (pokemon(); as p) {
            @for (selected of [p]; track selected.id) {
              <img class="boss-sprite" [src]="bossSprite()" [alt]="pokemonName()" />
            }
            <div>
              <h3>{{ pokemonName() }}</h3>
              <div class="boss-toggles">
                <mat-checkbox [formControl]="bossShinyControl">Shiny</mat-checkbox>
                <mat-checkbox [formControl]="bossOscuroControl">Oscuro</mat-checkbox>
              </div>
            </div>
          } @else {
            <mat-icon class="boss-empty-icon" aria-hidden="true">pest_control</mat-icon>
            <p class="boss-empty">Selecciona un jefe de incursión.</p>
          }
        </div>

        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Nivel</mat-label>
            <mat-select [formControl]="levelIdControl" required>
              @for (nivel of niveles(); track nivel.id) {
                <mat-option [value]="nivel.id">
                  {{ nivel.descripcion }}
                </mat-option>
              }
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Color del gimnasio</mat-label>
            <mat-select [formControl]="gymColorControl" required>
              <mat-option value="yellow">💛 Amarillo</mat-option>
              <mat-option value="blue">💙 Azul</mat-option>
              <mat-option value="red">❤ Rojo</mat-option>
              <mat-option value="white">🤍 Blanco</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Clima</mat-label>
            <input matInput [formControl]="weatherControl" placeholder="Soleado, lluvia..." autocomplete="off"/>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Ronda</mat-label>
            <input matInput type="number" min="1" max="6" step="1" [formControl]="roundControl" placeholder="1" />
            @if (roundControl.hasError('required')) {
              <mat-error>La ronda es obligatoria</mat-error>
            }
            @if (roundControl.hasError('min')) {
              <mat-error>La ronda mínima es 1</mat-error>
            }
            @if (roundControl.hasError('max')) {
              <mat-error>La ronda máxima es 6</mat-error>
            }
            @if (roundControl.hasError('notNumeric')) {
              <mat-error>Solo se permiten números</mat-error>
            }
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Hora</mat-label>
            <input matInput type="time" [formControl]="timeControl" required />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Cantidad confirmados</mat-label>
            <input matInput type="number" min="1" max="20" step="1" [formControl]="confirmedControl" placeholder="1" />
            @if (confirmedControl.hasError('required')) {
              <mat-error>Los confirmados son obligatorios</mat-error>
            }
            @if (confirmedControl.hasError('min')) {
              <mat-error>El mínimo de confirmados es 1</mat-error>
            }
            @if (confirmedControl.hasError('max')) {
              <mat-error>El máximo de confirmados es 20</mat-error>
            }
            @if (confirmedControl.hasError('notNumeric')) {
              <mat-error>Solo se permiten números</mat-error>
            }
          </mat-form-field>

          <mat-checkbox [formControl]="mapUrlControl">URL mapa</mat-checkbox>
        </div>

        <div class="form-actions">
          <button mat-flat-button color="primary" type="submit" (click)="generate()" [disabled]="!form.valid">
            Generar formato
          </button>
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
      max-width: var(--rp-page-max-width);
      margin: 0 auto;
      padding: var(--rp-page-padding);
    }
    .gym-summary {
      margin-bottom: 20px;
    }
    .gym-summary h1 {
      margin: 0 0 4px;
      font-size: 1.75rem;
      font-weight: 700;
      letter-spacing: 0.2px;
    }
    .gym-summary p {
      margin: 2px 0;
      opacity: 0.85;
    }

    /* Mapa integrado: radio mayor y sombra (D5). */
    .map {
      margin-bottom: 24px;
      border-radius: var(--rp-radius-lg);
      overflow: hidden;
      box-shadow: var(--rp-elevation-2);
    }
    .map iframe {
      display: block;
    }

    .boss {
      display: flex;
      align-items: center;
      gap: 16px;
      margin-bottom: 20px;
      padding: 12px 16px;
      /* Superficie semitransparente del lenguaje fractal (ambos temas). */
      background: var(--rp-surface);
      border: 1px solid var(--rp-outline);
      border-radius: var(--rp-radius-md);
    }

    /* Transición suave del sprite al seleccionar un jefe: el @for con track
       recrea la imagen cuando cambia el jefe y la animación se ejecuta de nuevo. */
    .boss-sprite {
      width: 80px;
      height: 80px;
      object-fit: contain;
      animation: sprite-in var(--rp-transition-slow);
    }
    @keyframes sprite-in {
      from {
        opacity: 0;
        transform: scale(0.8);
      }
      to {
        opacity: 1;
        transform: scale(1);
      }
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
      margin: 0;
    }
    .boss-empty-icon {
      font-size: 40px;
      width: 40px;
      height: 40px;
      opacity: 0.4;
    }
    .form-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 16px;
      margin-bottom: 20px;
      align-items: center;
    }
    .form-actions {
      display: flex;
      justify-content: flex-start;
    }
    .form-actions button {
      border-radius: var(--rp-radius-sm);
      padding: 0 24px;
    }

    /* Sección de texto generado: fondo elevado y fuente monoespaciada (D5). */
    .generated {
      margin-top: 24px;
    }
    .generated h2 {
      font-size: 1.2rem;
      margin: 0 0 8px;
    }
    .generated pre {
      background: var(--rp-surface);
      border: 1px solid var(--rp-outline);
      border-radius: var(--rp-radius-md);
      box-shadow: var(--rp-elevation-1);
      padding: 16px;
      white-space: pre-wrap;
      overflow-x: auto;
      font-family: 'Roboto Mono', ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 0.9rem;
      line-height: 1.5;
    }
  `],
})
/**
 * Formulario de la raid: muestra el gimnasio seleccionado con su mapa, permite
 * rellenar los datos de la incursión, generar el texto formateado y copiarlo.
 */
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
  /**
   * Vista reactiva del toggle shiny: un FormControl no es una señal, por lo que un
   * computed que lea `.value` no se recalcula al cambiarlo. Con toSignal el sprite
   * del jefe pasa de normal a shiny (y viceversa) al activar el checkbox.
   */
  private readonly bossShiny = toSignal(
    this.bossShinyControl.valueChanges.pipe(startWith(this.bossShinyControl.value)),
  );
  bossOscuroControl = new FormControl(false);
  levelIdControl = new FormControl<string | null>(null, [Validators.required]);
  gymColorControl = new FormControl('', [Validators.required]);
  weatherControl = new FormControl('');
  roundControl = new FormControl(1, [Validators.required, Validators.min(1), Validators.max(6), onlyNumeric]);
  mapUrlControl = new FormControl(false);
  timeControl = new FormControl('', [Validators.required]);
  confirmedControl = new FormControl(1, [Validators.required, Validators.min(1), Validators.max(20), onlyNumeric]);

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

  /**
   * URL del mapa centrado en las coordenadas del gimnasio.
   *
   * Usa el endpoint oficial de embedding de OpenStreetMap (`export/embed.html`):
   * la página principal de OSM envía la CSP `frame-ancestors 'self'` y bloquea
   * el iframe. El bbox (~500 m) define el zoom del mapa embedido.
   */
  mapUrl = computed(() => {
    const gym = this.gym();
    if (!gym) {
      return '';
    }
    const { latitude: lat, longitude: lon } = gym.coordinates;
    const delta = 0.005;
    const bbox = `${lon - delta},${lat - delta},${lon + delta},${lat + delta}`;
    return ɵbypassSanitizationTrustResourceUrl(
      `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=transportmap&marker=${lat},${lon}`);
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
      this.bossShiny() ? p.sprites.front_shiny : p.sprites.front_default);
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
      },
      error: (e) => {
        this.niveles.set([]);
      },
    });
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
      levelId: this.levelIdControl.value ?? '',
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
