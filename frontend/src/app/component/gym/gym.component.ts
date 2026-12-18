import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DomSanitizer } from '@angular/platform-browser';
import { httpResource } from '@angular/common/http';
import { startWith } from 'rxjs';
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
import { Level } from '../../models/level';
import { Pokemon } from '../../models/pokemon';
import { GymColor, RaidFormData } from '../../models/raid-form';
import { POKEMON_TYPE_COLORS, typeIconUrl } from '../../models/pokemon-type-colors';
import { GymSelectionService } from '../../service/gym-selection.service';
import { LevelService } from '../../service/level.service';
import { FormatService } from '../../service/format.service';
import { RaidsService } from '../../service/raids.service';
import { RaidCreateRequest, toIsoWithOffset } from '../../models/raid';
import { PokemonSearchComponent } from '../pokemon-search/pokemon-search.component';
import { TypePillComponent } from '../shared/type-pill/type-pill.component';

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
  changeDetection: ChangeDetectionStrategy.OnPush,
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
    TypePillComponent,
  ],
  templateUrl: './gym.component.html',
  styleUrl: './gym.component.scss',
})
/**
 * Formulario de la raid: muestra el gimnasio seleccionado con su mapa, permite
 * rellenar los datos de la incursión, generar el texto formateado y copiarlo.
 */
export class GymComponent {
  fb = inject(FormBuilder);
  gymSelection = inject(GymSelectionService);
  levelService = inject(LevelService);
  formatService = inject(FormatService);
  clipboard = inject(Clipboard);
  router = inject(Router);
  snackBar = inject(MatSnackBar);
  raidsService = inject(RaidsService);
  sanitizer = inject(DomSanitizer);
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
  bossDarkControl = new FormControl(false);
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
    bossDark: this.bossDarkControl,
    levelId: this.levelIdControl,
    gymColor: this.gymColorControl,
    weatherBoosted: this.weatherControl,
    round: this.roundControl,
    mapUrl: this.mapUrlControl,
    time: this.timeControl,
    confirmed: this.confirmedControl,
  });

  gym = signal<Gym | null>(null);
  /**
   * Catálogo de niveles: lo lee `httpResource()`, que cancela la petición al destruir
   * el componente (antes era un `subscribe` manual que sobrevivía a la destrucción).
   * Ante un error el recurso no tiene valor y la lista queda vacía, como antes.
   */
  private readonly levelsResource = httpResource<Level[]>(() =>
    this.levelService.getLevelsRequest(),
  );
  readonly levels = computed(() => this.levelsResource.value() ?? []);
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
    return this.sanitizer.bypassSecurityTrustResourceUrl(
      `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=transportmap&marker=${lat},${lon}`,
    );
  });

  /** Nombre del jefe seleccionado con mayúscula inicial (null-safe para el template). */
  pokemonName = computed(() => capitalizeName(this.pokemon()?.name ?? ''));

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

  /**
   * Marca de agua del panel del jefe: icono del primer tipo. `computed` para
   * no invocar un método del template en cada ciclo de change detection.
   */
  bossWatermark = computed(() => {
    const type = this.firstType();
    return type ? typeIconUrl(type) : '';
  });

  private colorOf(type: string): string {
    return (POKEMON_TYPE_COLORS as Record<string, string>)[type] ?? '#919AA2';
  }

  /**
   * Sprite del jefe: ilustración oficial shiny si el toggler está activo,
   * normal en caso contrario (el catálogo siempre provee ambos sprites).
   */
  bossSprite = computed(() => {
    const p = this.pokemon();
    if (!p) {
      return '';
    }
    const url = this.bossShiny() ? p.sprites.front_shiny : p.sprites.front_default;
    return this.sanitizer.bypassSecurityTrustResourceUrl(url);
  });

  constructor() {
    const gym = this.gymSelection.selectedGym();
    this.gym.set(gym);
  }

  onPokemonSelected(pokemon: Pokemon | null): void {
    this.pokemon.set(pokemon);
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
    const level = this.levels().find((n) => n.id === this.levelIdControl.value);
    if (!level) {
      return;
    }

    const data: RaidFormData = {
      bossId: this.bossIdControl.value ?? 0,
      bossName: this.bossNameControl.value ?? '',
      bossTypes: this.pokemon()?.types ?? [],
      bossShiny: this.bossShinyControl.value ?? false,
      bossDark: this.bossDarkControl.value ?? false,
      levelId: this.levelIdControl.value ?? '',
      gymColor: this.gymColorControl.value as GymColor,
      weatherBoosted: this.weatherControl.value ?? false,
      round: Number(this.roundControl.value || 0),
      mapUrl: this.mapUrlControl.value ?? false,
      time: this.timeControl.value ?? '',
      confirmed: Number(this.confirmedControl.value || 0),
    };

    const text = this.formatService.buildFormat(data, gym, level);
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
    const level = this.levels().find((n) => n.id === this.levelIdControl.value);
    if (!level) {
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
      bossDark: this.bossDarkControl.value ?? false,
      levelId: level.id,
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
