import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { startWith } from 'rxjs';
import { ɵbypassSanitizationTrustResourceUrl } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormControl,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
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
import {
  POKEMON_TYPE_COLORS,
  POKEMON_TYPE_LABELS,
  typeTextColor as textColorFor,
  typeIconUrl,
} from '../../models/pokemon-type-colors';
import { GymSelectionService } from '../../service/gym-selection.service';
import { NivelesService } from '../../service/niveles.service';
import { FormatService } from '../../service/format.service';
import { RaidsService } from '../../service/raids.service';
import { RaidCreateRequest, toIsoWithOffset } from '../../models/raid';
import { PokemonSearchComponent } from '../pokemon-search/pokemon-search.component';

/**
 * Pone en mayúscula la primera letra de un nombre (la API de Pokémon devuelve
 * los nombres en minúsculas). No se usa titlecase para no alterar nombres
 * compuestos como "Mr. Mime".
 */
function capitalizeName(name: string): string {
  return name.charAt(0).toUpperCase() + name.slice(1);
}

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

        <div class="boss-card" [style.--rp-boss-tint]="firstTypeColor()">
          @if (pokemon(); as p) {
            <div class="boss-info">
              <span class="boss-number">N°{{ pokedexNumber() }}</span>
              <h3 class="boss-name">{{ pokemonName() }}</h3>
              <div class="boss-types">
                @for (type of p.types ?? []; track type) {
                  <span
                    class="type-pill"
                    [style.background]="typeColor(type)"
                    [style.color]="typeTextColor(type)"
                  >
                    <span class="type-pill-icon">
                      <img [src]="typeIcon(type)" alt="" />
                    </span>
                    <span class="type-pill-label">{{ typeLabel(type) }}</span>
                  </span>
                }
              </div>
              <div class="boss-toggles">
                <mat-checkbox [formControl]="bossShinyControl">Shiny</mat-checkbox>
                <mat-checkbox [formControl]="bossOscuroControl">Oscuro</mat-checkbox>
                <mat-checkbox [formControl]="weatherControl">Clima potenciado</mat-checkbox>
              </div>
            </div>
            <div class="boss-panel" [style.background]="panelColor()">
              @if (firstType(); as t) {
                <img class="boss-watermark" [src]="typeIcon(t)" alt="" />
              }
              @for (selected of [p]; track selected.id) {
                <img
                  class="boss-sprite"
                  [src]="bossSprite()"
                  [alt]="pokemonName()"
                  (error)="onSpriteError()"
                />
              }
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
              <mat-option value="yellow">Amarillo</mat-option>
              <mat-option value="blue">Azul</mat-option>
              <mat-option value="red">Rojo</mat-option>
              <mat-option value="white">Blanco</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>Ronda</mat-label>
            <input
              matInput
              type="number"
              min="1"
              max="6"
              step="1"
              [formControl]="roundControl"
              placeholder="1"
            />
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
            <input
              matInput
              type="number"
              min="1"
              max="20"
              step="1"
              [formControl]="confirmedControl"
              placeholder="1"
            />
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
          <button
            mat-flat-button
            color="primary"
            type="submit"
            (click)="generate()"
            [disabled]="!form.valid"
          >
            Generar formato
          </button>
          <button
            mat-stroked-button
            class="publish-button"
            type="button"
            (click)="publish()"
            [disabled]="!form.valid || publishing()"
          >
            {{ publishing() ? 'Publicando…' : 'Publicar raid' }}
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
  styles: [
    `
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

      /* Card del jefe según el diseño de Figma: información a la izquierda y
       panel de color del tipo a la derecha, sobre un tinte del mismo color. */
      .boss-card {
        display: flex;
        align-items: stretch;
        gap: 16px;
        margin-bottom: 20px;
        padding: 16px;
        background:
          linear-gradient(
            color-mix(in srgb, var(--rp-boss-tint, transparent) 16%, transparent),
            color-mix(in srgb, var(--rp-boss-tint, transparent) 16%, transparent)
          ),
          var(--rp-surface);
        border: 1px solid var(--rp-outline);
        border-radius: var(--rp-radius-lg);
      }
      .boss-info {
        flex: 1;
        min-width: 0;
        display: flex;
        flex-direction: column;
        justify-content: center;
        gap: 8px;
      }
      .boss-number {
        font-weight: 700;
        font-size: 0.9rem;
        opacity: 0.75;
        letter-spacing: 0.3px;
      }
      .boss-name {
        margin: 0;
        font-size: 1.6rem;
        font-weight: 800;
        line-height: 1.1;
      }
      .boss-types {
        display: flex;
        flex-wrap: wrap;
        gap: 8px;
      }
      .type-pill {
        display: inline-flex;
        align-items: center;
        gap: 6px;
        padding: 4px 12px 4px 4px;
        border-radius: var(--rp-radius-pill);
        font-weight: 600;
        font-size: 0.85rem;
      }
      .type-pill-icon {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        width: 24px;
        height: 24px;
        border-radius: 50%;
        background: #ffffff;
      }
      .type-pill-icon img {
        width: 16px;
        height: 16px;
      }
      .boss-toggles {
        display: flex;
        flex-wrap: wrap;
        gap: 4px 16px;
      }
      .boss-panel {
        position: relative;
        flex: 0 0 148px;
        align-self: center;
        height: 148px;
        border-radius: var(--rp-radius-lg);
        overflow: hidden;
        display: flex;
        align-items: center;
        justify-content: center;
      }
      /* Móvil: la card se apila (información arriba, panel del sprite centrado
       debajo) para que los checkboxes no desborden sobre el sprite. */
      @media (max-width: 520px) {
        .boss-card {
          flex-direction: column;
        }
        .boss-panel {
          align-self: center;
        }
      }
      /* Marca de agua: el icono del tipo, grande y en un tinte más claro del
       color del panel, como el mockup de Figma. */
      .boss-watermark {
        position: absolute;
        width: 130%;
        height: 130%;
        object-fit: contain;
        opacity: 0.45;
        filter: brightness(1.7) saturate(0.8);
        transform: rotate(-8deg);
      }
      /* Transición suave del sprite al seleccionar un jefe: el @for con track
       recrea la imagen cuando cambia el jefe y la animación se ejecuta de nuevo. */
      .boss-sprite {
        position: relative;
        width: 112px;
        height: 112px;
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
        gap: 12px;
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
    `,
  ],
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
  raidsService = inject(RaidsService);
  /** Evita doble envío mientras la publicación está en vuelo. */
  readonly publishing = signal(false);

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
  /** Checkbox "Clima potenciado": marca al jefe como potenciado por el clima. */
  weatherControl = new FormControl(false);
  roundControl = new FormControl(1, [
    Validators.required,
    Validators.min(1),
    Validators.max(6),
    onlyNumeric,
  ]);
  mapUrlControl = new FormControl(false);
  timeControl = new FormControl('', [Validators.required]);
  confirmedControl = new FormControl(1, [
    Validators.required,
    Validators.min(1),
    Validators.max(20),
    onlyNumeric,
  ]);

  form = this.fb.group({
    bossId: this.bossIdControl,
    bossName: this.bossNameControl,
    bossShiny: this.bossShinyControl,
    bossOscuro: this.bossOscuroControl,
    levelId: this.levelIdControl,
    gymColor: this.gymColorControl,
    weatherBoosted: this.weatherControl,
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
      `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=transportmap&marker=${lat},${lon}`,
    );
  });

  /** Nombre del jefe seleccionado con mayúscula inicial (null-safe para el template). */
  pokemonName = computed(() => capitalizeName(this.pokemon()?.name ?? ''));

  /** Sprite roto: activa el fallback al sprite clásico derivado del id. */
  private readonly spriteBroken = signal(false);

  /** Número de Pokédex con cero a la izquierda (N°001). */
  pokedexNumber = computed(() => {
    const p = this.pokemon();
    return p ? String(p.id).padStart(3, '0') : '';
  });

  /** Primer tipo del jefe: da color al panel, la marca de agua y el tinte. */
  firstType = computed(() => this.pokemon()?.types?.[0] ?? '');

  firstTypeColor = computed(() => this.colorOf(this.firstType()));

  panelColor = computed(() => {
    const type = this.firstType();
    return type ? this.colorOf(type) : 'var(--rp-surface-strong)';
  });

  typeColor(type: string): string {
    return this.colorOf(type);
  }

  typeLabel(type: string): string {
    return (POKEMON_TYPE_LABELS as Record<string, string>)[type] ?? type;
  }

  /** Color de texto legible sobre la pastilla del tipo. */
  typeTextColor(type: string): string {
    return textColorFor(this.colorOf(type));
  }

  typeIcon(type: string): string {
    return typeIconUrl(type);
  }

  private colorOf(type: string): string {
    return (POKEMON_TYPE_COLORS as Record<string, string>)[type] ?? '#919AA2';
  }

  /**
   * Sprite del jefe: shiny si el toggler está activo, normal en caso contrario.
   * Si la ilustración oficial no carga, cae al sprite clásico del id.
   */
  bossSprite = computed(() => {
    const p = this.pokemon();
    if (!p) {
      return '';
    }
    let url: string;
    if (this.spriteBroken()) {
      const classic = 'https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/';
      url = this.bossShiny() ? `${classic}shiny/${p.id}.png` : `${classic}${p.id}.png`;
    } else {
      url = this.bossShiny() ? p.sprites.front_shiny : p.sprites.front_default;
    }
    return ɵbypassSanitizationTrustResourceUrl(url);
  });

  onSpriteError(): void {
    this.spriteBroken.set(true);
  }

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
      error: () => {
        this.niveles.set([]);
      },
    });
  }

  onPokemonSelected(pokemon: Pokemon | null): void {
    this.pokemon.set(pokemon);
    this.spriteBroken.set(false);
    if (pokemon) {
      this.bossIdControl.setValue(pokemon.id);
      this.bossNameControl.setValue(capitalizeName(pokemon.name));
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
      bossTypes: this.pokemon()?.types ?? [],
      bossShiny: this.bossShinyControl.value ?? false,
      bossOscuro: this.bossOscuroControl.value ?? false,
      levelId: this.levelIdControl.value ?? '',
      gymColor: this.gymColorControl.value as GymColor,
      weatherBoosted: this.weatherControl.value ?? false,
      round: Number(this.roundControl.value || 0),
      mapUrl: this.mapUrlControl.value ?? false,
      time: this.timeControl.value ?? '',
      confirmed: Number(this.confirmedControl.value || 0),
    };

    const text = this.formatService.buildFormat(data, gym, nivel);
    this.generatedText.set(text);
    this.clipboard.copy(text);
    this.snackBar.open('Texto copiado al portapapeles', 'Cerrar', { duration: 5000 });
  }

  /**
   * Publica la raid en el backend y navega a la pantalla de raids. La hora del
   * formulario (HH:MM local) se combina con la fecha de hoy y se envía en
   * ISO-8601 con el offset del cliente; el backend la valida contra su reloj
   * (ventana [ahora, ahora+3h]). Si el backend la rechaza, se muestra el error
   * y se permanece en el formulario.
   */
  publish(): void {
    const gym = this.gym();
    if (!gym || !this.form.valid || this.publishing()) {
      return;
    }
    const nivel = this.niveles().find((n) => n.id === this.levelIdControl.value);
    if (!nivel) {
      return;
    }
    const [hours, minutes] = (this.timeControl.value ?? '').split(':').map((part) => Number(part));
    const now = new Date();
    const raidDateTime = new Date(
      now.getFullYear(),
      now.getMonth(),
      now.getDate(),
      hours || 0,
      minutes || 0,
      0,
    );
    const request: RaidCreateRequest = {
      gymId: gym.id,
      bossId: this.bossIdControl.value ?? 0,
      bossName: this.bossNameControl.value ?? '',
      bossTypes: this.pokemon()?.types ?? [],
      bossShiny: this.bossShinyControl.value ?? false,
      bossDark: this.bossOscuroControl.value ?? false,
      nivelId: nivel.id,
      gymColor: this.gymColorControl.value ?? '',
      weatherBoosted: this.weatherControl.value ?? false,
      round: Number(this.roundControl.value ?? 1),
      initialConfirmed: Number(this.confirmedControl.value ?? 1),
      raidTime: toIsoWithOffset(raidDateTime),
    };
    this.publishing.set(true);
    this.raidsService.createRaid(request).subscribe({
      next: () => this.router.navigate(['/raids']),
      error: (e: unknown) => {
        this.publishing.set(false);
        const message =
          (e as { error?: { message?: string } })?.error?.message ?? 'No se pudo publicar la raid';
        this.snackBar.open(message, 'Cerrar', { duration: 6000 });
      },
    });
  }

  goBack(): void {
    this.router.navigate(['/']);
  }
}
