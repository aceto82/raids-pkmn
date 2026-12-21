import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { DomSanitizer } from '@angular/platform-browser';
import { httpResource } from '@angular/common/http';
import { finalize, startWith } from 'rxjs';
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

import type { Gym } from '@features/gyms/models/gym';
import type { Level } from '@features/levels/models/level';
import type { Pokemon } from '@features/pokemons/models/pokemon';
import type { GymColor, RaidFormData } from '@features/raid-form/models/raid-form';
import { POKEMON_TYPE_COLORS, typeIconUrl } from '@shared/utils/pokemon-type-colors';
import { GymSelectionService } from '@features/gyms/gym-selection.service';
import { LevelService } from '@features/levels/level.service';
import { FormatService } from '@features/raid-form/format.service';
import { buildOsmEmbedUrl } from '@shared/utils/osm';
import { RaidsService } from '@features/raids/raids.service';
import { RaidCreateRequest, toIsoWithOffset } from '@features/raids/models/raid';
import { PokemonSearchComponent } from '@features/pokemons/pokemon-search/pokemon-search.component';
import { TypePillComponent } from '@shared/ui/type-pill/type-pill.component';

/**
 * Pone en mayúscula la primera letra de un nombre (la API de Pokémon devuelve
 * los nombres en minúsculas). No se usa titlecase para no alterar nombres
 * compuestos como "Mr. Mime".
 */
function capitalizeName(name: string): string {
  return name.charAt(0).toUpperCase() + name.slice(1);
}

/**
 * Respaldo del `type="time"` nativo: navegadores sin soporte o un valor pegado pueden
 * dejar el control con algo que no es `HH:MM`, y ese valor no debe colarse en el envío.
 */
const TIME_FORMAT = /^\d{2}:\d{2}$/;

/**
 * Convierte `HH:MM` en horas y minutos, o `null` si el valor no es una hora válida.
 * Nunca sustituye un valor inválido por una hora por defecto.
 */
function parseTime(value: string): { hours: number; minutes: number } | null {
  const match = TIME_FORMAT.exec(value);
  if (!match) {
    return null;
  }
  const hours = Number(match[0].slice(0, 2));
  const minutes = Number(match[0].slice(3, 5));
  return hours <= 23 && minutes <= 59 ? { hours, minutes } : null;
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
  templateUrl: './raid-form.component.html',
  styleUrl: './raid-form.component.scss',
})
/**
 * Formulario de la raid: muestra el gimnasio seleccionado con su mapa, permite
 * rellenar los datos de la incursión, generar el texto formateado y copiarlo.
 */
export class RaidFormComponent {
  private readonly fb = inject(FormBuilder);
  private readonly gymSelection = inject(GymSelectionService);
  private readonly levelService = inject(LevelService);
  private readonly formatService = inject(FormatService);
  private readonly clipboard = inject(Clipboard);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);
  private readonly raidsService = inject(RaidsService);
  private readonly sanitizer = inject(DomSanitizer);
  /** Evita doble envío mientras la publicación está en vuelo. */
  readonly publishing = signal(false);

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
  gymColorControl = new FormControl<GymColor | null>(null, [Validators.required]);
  /** Checkbox "Clima potenciado": marca al jefe como potenciado por el clima. */
  weatherControl = new FormControl(false);
  roundControl = new FormControl(1, [
    Validators.required,
    Validators.min(1),
    Validators.max(6),
    onlyNumeric,
  ]);
  mapUrlControl = new FormControl(false);
  timeControl = new FormControl('', [Validators.required, Validators.pattern(TIME_FORMAT)]);
  confirmedControl = new FormControl(1, [
    Validators.required,
    Validators.min(1),
    Validators.max(20),
    onlyNumeric,
  ]);

  form = this.fb.group({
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
   * Ante un error la lista queda vacía y `levelsLoadError` expone el fallo para que
   * el template lo informe al usuario en vez de dejar el selector vacío sin aviso.
   */
  private readonly levelsResource = httpResource<Level[]>(() =>
    this.levelService.getLevelsRequest(),
  );
  /**
   * Lista de niveles para el selector. Se consulta `error()` antes que `value()` a
   * propósito: leer `value()` con el recurso en estado de error lanza, y eso reventaría
   * el `@for` del template justo cuando hay que mostrar el aviso del fallo.
   */
  readonly levels = computed(() =>
    this.levelsResource.error() ? [] : (this.levelsResource.value() ?? []),
  );
  /** Fallo en la carga del catálogo de niveles (`undefined` mientras carga o si ok). */
  readonly levelsLoadError = computed(() => this.levelsResource.error());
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
    const { latitude, longitude } = gym.coordinates;
    return this.sanitizer.bypassSecurityTrustResourceUrl(buildOsmEmbedUrl(latitude, longitude));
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

  /**
   * La señal `pokemon` es la única fuente de verdad del jefe: `bossId` y
   * `bossName` se derivan de ella al generar y publicar; no hay controles
   * paralelos que sincronizar a mano.
   */
  onPokemonSelected(pokemon: Pokemon | null): void {
    this.pokemon.set(pokemon);
  }

  /**
   * Genera el texto formateado, lo copia al portapapeles y muestra un aviso.
   */
  generate(): void {
    // La validez se comprueba primero: cualquier campo inválido (nivel, color,
    // hora…) se marca como tocado para que el error sea visible junto al campo.
    if (!this.form.valid) {
      // Formulario inválido: se marcan todos los campos como tocados para que los
      // errores de validación sean visibles junto a cada campo (el requisito
      // "Formulario de la raid" exige mostrar el error; change
      // harden-frontend-open-findings, design D5).
      this.form.markAllAsTouched();
      return;
    }
    const gym = this.gym();
    const boss = this.pokemon();
    const gymColor = this.gymColorControl.value;
    if (!gym || !boss || !gymColor) {
      return;
    }
    const level = this.levels().find((n) => n.id === this.levelIdControl.value);
    if (!level) {
      return;
    }

    const data: RaidFormData = {
      bossId: boss.id,
      bossName: capitalizeName(boss.name),
      bossTypes: boss.types,
      bossShiny: this.bossShinyControl.value ?? false,
      bossDark: this.bossDarkControl.value ?? false,
      levelId: this.levelIdControl.value ?? '',
      gymColor,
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
    const boss = this.pokemon();
    const gymColor = this.gymColorControl.value;
    if (!gym || !boss || !gymColor || !this.form.valid || this.publishing()) {
      return;
    }
    const level = this.levels().find((n) => n.id === this.levelIdControl.value);
    if (!level) {
      return;
    }
    // Defensivo: el formulario inválido ya impide llegar aquí, pero una hora que no
    // sea `HH:MM` no debe convertirse calladamente en 00:00.
    const time = parseTime(this.timeControl.value ?? '');
    if (!time) {
      return;
    }
    const now = new Date();
    const raidDateTime = new Date(
      now.getFullYear(),
      now.getMonth(),
      now.getDate(),
      time.hours,
      time.minutes,
      0,
    );
    const request: RaidCreateRequest = {
      gymId: gym.id,
      bossId: boss.id,
      bossName: capitalizeName(boss.name),
      bossTypes: boss.types,
      bossShiny: this.bossShinyControl.value ?? false,
      bossDark: this.bossDarkControl.value ?? false,
      levelId: level.id,
      gymColor,
      weatherBoosted: this.weatherControl.value ?? false,
      round: Number(this.roundControl.value ?? 1),
      initialConfirmed: Number(this.confirmedControl.value ?? 1),
      raidTime: toIsoWithOffset(raidDateTime),
    };
    this.publishing.set(true);
    // `finalize` garantiza el reset también cuando la navegación posterior al éxito
    // lanza: sin él el botón quedaría bloqueado indefinidamente.
    this.raidsService
      .createRaid(request)
      .pipe(finalize(() => this.publishing.set(false)))
      .subscribe({
        next: () => this.router.navigate(['/raids']),
        error: (e: unknown) => {
          const message =
            (e as { error?: { message?: string } })?.error?.message ??
            'No se pudo publicar la raid';
          this.snackBar.open(message, 'Cerrar', { duration: 6000 });
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/']);
  }
}
