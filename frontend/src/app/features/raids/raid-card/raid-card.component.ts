import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { Clipboard } from '@angular/cdk/clipboard';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatTooltipModule } from '@angular/material/tooltip';

import { environment } from '@env/environment';
import { pokemonTypeColor } from '@shared/utils/pokemon-type-colors';
import { formatDistanceKm } from '@shared/utils/geo-distance';
import type { Raid } from '@features/raids/models/raid';
import { TypePillComponent } from '@shared/ui/type-pill/type-pill.component';
import { FormatService } from '@features/raid-form/format.service';
import { GYM_COLORS } from '@features/raid-form/models/raid-form';
import type { RaidFormData } from '@features/raid-form/models/raid-form';

/** Máximo de confirmados que representa la barra de progreso de la tarjeta. */
export const MAX_CONFIRMED = 20;

/**
 * Tarjeta de raid del listado (change extract-frontend-subcomponents): combina
 * el diseño de las tarjetas de Pokémon (jefe, sprite, tipos, badges) y el de
 * los gimnasios (nombre y dirección), con confirmación de asistencia y borrado.
 *
 * Componente presentacional: recibe la raid y reenvía las acciones al caller
 * (`openMap`, `delete`, `toggleConfirm` con el `$event` original para que este
 * haga `stopPropagation`). La hora se formatea con `DatePipe` (formato 12h
 * `h:mm a`, idéntico al método `formatTime` que reemplaza); el locale `es` no
 * está registrado en la app y CLDR renderizaría "p. m." en vez de "PM".
 * La copia del texto para redes se hace dentro de la tarjeta (como en
 * `gym-card`), con `stopPropagation()` para no abrir el modal de mapa.
 */
@Component({
  selector: 'app-raid-card',
  standalone: true,
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTooltipModule,
    TypePillComponent,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './raid-card.component.html',
  styleUrl: './raid-card.component.scss',
})
export class RaidCardComponent {
  private readonly sanitizer = inject(DomSanitizer);
  private readonly clipboard = inject(Clipboard);
  private readonly snackBar = inject(MatSnackBar);
  private readonly formatService = inject(FormatService);

  /** Raid a representar; el caller la pasa tal cual viene del listado. */
  readonly raid = input.required<Raid>();

  /**
   * Modo público (change add-public-raid-share-view): la vista compartida sin
   * sesión oculta las acciones que requieren sesión (confirmar asistencia y
   * abrir el modal de mapa, porque el mapa ya va en línea debajo) y conserva
   * copiar y compartir.
   */
  readonly publicMode = input<boolean>(false);

  /** Activación del botón "Ver mapa": abrir el modal de mapa del gimnasio. */
  readonly openMap = output<Raid>();
  /** Clic en eliminar; lleva el `$event` para que el caller haga stopPropagation. */
  readonly delete = output<{ raid: Raid; event: Event }>();
  /** Clic en confirmar/quitar confirmación; igual que `delete` con `$event`. */
  readonly toggleConfirm = output<{ raid: Raid; event: Event }>();

  /** Máximo de la barra de progreso, expuesto al template. */
  readonly maxConfirmed = MAX_CONFIRMED;

  /** Tinte de la card: color del primer tipo del jefe. */
  readonly bossTint = computed(() => pokemonTypeColor(this.firstType()));

  /** Fondo del panel del sprite; superficie neutra si la raid no trae tipos. */
  readonly panelColor = computed(() => {
    const type = this.firstType();
    return type ? pokemonTypeColor(type) : 'var(--rp-surface-strong)';
  });

  /** Porcentaje de la barra (0–100), clampado al máximo para no desbordar. */
  readonly progressPercent = computed(() =>
    Math.min(100, (this.raid().confirmedCount / MAX_CONFIRMED) * 100),
  );

  /** Texto accesible del progreso, expuesto solo a asistencias técnicas. */
  readonly confirmedText = computed(
    () => `${this.raid().confirmedCount} de ${MAX_CONFIRMED} confirmados`,
  );

  /** Conteo visible debajo de la barra, en formato `N de 20`. */
  readonly confirmedShort = computed(() => `${this.raid().confirmedCount} de ${MAX_CONFIRMED}`);

  /** Color del icono del gimnasio según el equipo (`gymColor`). */
  readonly gymColorHex = computed(() => GYM_COLORS[this.raid().gymColor]);

  /**
   * Etiqueta de distancia con 1 decimal y contexto (p. ej. "3,2 km"); vacía
   * cuando la raid no trae `distanceKm` (filtro de cercanía inactivo).
   */
  readonly distanceLabel = computed(() => {
    const distanceKm = this.raid().distanceKm;
    return distanceKm === null || distanceKm === undefined ? '' : formatDistanceKm(distanceKm);
  });

  private firstType(): string {
    return this.raid().bossTypes[0] ?? '';
  }

  /**
   * Sprite del jefe: ilustración oficial shiny si está marcado, normal en caso
   * contrario; null si no hay sprite (el template muestra el icono de fallback).
   * `computed` para que el sanitizer solo se ejecute cuando cambia la raid,
   * igual que `bossTint`/`panelColor`. El tipo se infiere (SafeResourceUrl | null)
   * porque la URL confiable de Angular no es asignable a `string`.
   */
  readonly spriteUrl = computed(() => {
    const raid = this.raid();
    const url = raid.bossShiny ? raid.sprites?.front_shiny : raid.sprites?.front_default;
    return url ? this.sanitizer.bypassSecurityTrustResourceUrl(url) : null;
  });

  /**
   * URL compartible con OpenGraph de la raid (backend `/r/{id}`), la que se
   * difunde en WhatsApp, Discord o Telegram.
   */
  readonly shareUrl = computed(() => `${environment.backendUrl}/r/${this.raid().id}`);

  /**
   * Comparte la URL pública de la raid (change add-public-raid-share-view):
   * usa la Web Share API cuando el navegador la soporta y, si no está disponible
   * o el compartido falla, copia la URL al portapapeles como alternativa.
   */
  async share(): Promise<void> {
    const url = this.shareUrl();
    const title = `Raid ${this.raid().bossName}`;
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      try {
        await navigator.share({ title, url });
        return;
      } catch (error) {
        // El usuario canceló el menú compartido: no se copia nada ni se avisa.
        if (error instanceof DOMException && error.name === 'AbortError') {
          return;
        }
        // Cualquier otro rechazo cae en el copia al portapapeles.
      }
    }
    if (this.clipboard.copy(url)) {
      this.snackBar.open('Enlace de la raid copiado', 'Cerrar', { duration: 5000 });
    } else {
      this.snackBar.open('No se pudo copiar el enlace', 'Cerrar', { duration: 5000 });
    }
  }

  /**
   * Copia al portapapeles el texto formateado para redes sociales, reutilizando
   * el formato del formulario (`FormatService`) sin línea de Mapa; si la raid
   * no trae nivel, el texto omite la línea de nivel.
   */
  copy(): void {
    const raid = this.raid();
    const date = new Date(raid.raidTime);
    const pad = (n: number): string => String(n).padStart(2, '0');
    const data: RaidFormData = {
      bossId: raid.bossId,
      bossName: raid.bossName,
      bossTypes: raid.bossTypes,
      bossShiny: raid.bossShiny,
      bossDark: raid.bossDark,
      levelId: raid.level?.id ?? '',
      gymColor: raid.gymColor,
      weatherBoosted: raid.weatherBoosted,
      round: raid.round,
      mapUrl: false,
      time: `${pad(date.getHours())}:${pad(date.getMinutes())}`,
      confirmed: raid.confirmedCount,
    };
    const text = this.formatService.buildFormat(data, raid.gym, raid.level);
    // `Clipboard.copy()` devuelve si la escritura realmente tuvo lugar (el API
    // async del portapapeles puede fallar); el éxito solo se anuncia si es true.
    if (this.clipboard.copy(text)) {
      this.snackBar.open('Texto copiado al portapapeles', 'Cerrar', { duration: 5000 });
    } else {
      this.snackBar.open('No se pudo copiar al portapapeles', 'Cerrar', { duration: 5000 });
    }
  }
}
