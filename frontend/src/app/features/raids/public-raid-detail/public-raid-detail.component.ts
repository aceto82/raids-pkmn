import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { httpResource, HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';

import type { Raid } from '@features/raids/models/raid';
import { RaidsService } from '@features/raids/raids.service';
import { RaidCardComponent } from '@features/raids/raid-card/raid-card.component';
import { GymMapEmbedComponent } from '@shared/ui/gym-map-embed/gym-map-embed.component';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';

/**
 * Vista pública de una raid por id (change add-public-raid-share-view): destino
 * de la URL compartible del backend (`/r/{id}`). No requiere sesión ni aparece
 * en el navbar: muestra la misma card del listado en modo público (sin acciones
 * de sesión) y el mapa del gimnasio debajo, en línea.
 */
@Component({
  selector: 'app-public-raid-detail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ListStateComponent, RaidCardComponent, GymMapEmbedComponent, MatIconModule],
  templateUrl: './public-raid-detail.component.html',
  styleUrl: './public-raid-detail.component.scss',
})
export class PublicRaidDetailComponent {
  private readonly route = inject(ActivatedRoute);
  private readonly raidsService = inject(RaidsService);

  /** Id de la raid de la URL (`/raids/:id`). */
  readonly raidId = this.route.snapshot.paramMap.get('id') ?? '';

  /**
   * Recurso del detalle público: se relanza solo si cambia el id. El 404 de una
   * raid inexistente o ya inactiva se trata como "no disponible" y no como error
   * de red.
   */
  private readonly raidResource = httpResource<Raid>(() =>
    this.raidsService.getRaidRequest(this.raidId),
  );

  /** La raid cargada; `undefined` mientras carga o si la petición falló. */
  readonly raid = computed<Raid | undefined>(() =>
    this.raidResource.status() === 'error' ? undefined : (this.raidResource.value() ?? undefined),
  );

  /** Cargando la raid (aún no hay valor ni error). */
  readonly loading = computed(() => this.raidResource.isLoading());

  /**
   * La raid no existe o ya no está activa: 404 del endpoint público. El recurso
   * tipa el error como `Error`, así que se estrecha a `HttpErrorResponse` para
   * leer el código de estado.
   */
  readonly notFound = computed(() => {
    const error = this.raidResource.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  });

  /** Cualquier otro fallo de la petición (red, 5xx). */
  readonly error = computed(() => this.raidResource.status() === 'error' && !this.notFound());
}
