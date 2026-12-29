import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  OnDestroy,
  signal,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { httpResource } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSnackBar } from '@angular/material/snack-bar';
import { firstValueFrom } from 'rxjs';

import { GeolocationService } from '@core/geolocation/geolocation.service';
import { GeocodingService } from '@core/geolocation/geocoding.service';
import type { GymCoordinate } from '@features/gyms/gym-form/gym-map-picker/gym-map-picker.component';
import { GymMapPickerComponent } from '@features/gyms/gym-form/gym-map-picker/gym-map-picker.component';
import type { Gym } from '@features/gyms/models/gym';
import { GymsService, type GymWriteRequest } from '@features/gyms/gyms.service';

/**
 * Formulario de gimnasio para crear y editar (change gym-moderation-frontend).
 *
 * En modo edición se invoca con `?edit=<id>`: carga el gimnasio desde el
 * listado de administración y guarda con `PUT /api/v1/gyms/{id}` conservando
 * su estado. Las coordenadas se fijan con campos numéricos validados y un
 * mapa de OSM embebido como confirmación visual.
 */
@Component({
  selector: 'app-gym-form',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    GymMapPickerComponent,
  ],
  templateUrl: './gym-form.component.html',
  styleUrl: './gym-form.component.scss',
})
export class GymFormComponent implements OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly gymsService = inject(GymsService);
  private readonly geolocation = inject(GeolocationService);
  private readonly geocoding = inject(GeocodingService);
  private geocodeTimer: ReturnType<typeof setTimeout> | undefined;
  private geocodeAbort: AbortController | undefined;
  private destroyed = false;
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  private readonly queryParams = toSignal(this.route.queryParamMap);
  readonly editId = computed(() => this.queryParams()?.get('edit') ?? undefined);

  /**
   * Gimnasio en edición, cargado por id vía de administración
   * (`GET /api/v1/gyms/admin/{id}`): el listado `/admin` está paginado y ya no
   * trae el catálogo completo, así que buscarlo dentro de la primera página
   * fallaba para gimnasios fuera de ella. Se consulta `hasValue()` antes que
   * `value()`: en estado de error (p. ej. 404) leer `value()` lanzaría.
   */
  private readonly adminGym = httpResource<Gym>(() =>
    this.editId() ? this.gymsService.adminGymRequest(this.editId()!) : undefined,
  );
  readonly editingGym = computed(() =>
    this.adminGym.hasValue() ? (this.adminGym.value() ?? null) : null,
  );

  readonly form = this.fb.group({
    name: ['', Validators.required],
    address: ['', Validators.required],
    city: ['', Validators.required],
    latitude: [
      null as number | null,
      [Validators.required, Validators.min(-90), Validators.max(90)],
    ],
    longitude: [
      null as number | null,
      [Validators.required, Validators.min(-180), Validators.max(180)],
    ],
  });

  readonly submitting = signal(false);

  /** Evita peticiones de geolocalización concurrentes al pulsar varias veces. */
  readonly locating = signal(false);

  private readonly formValue = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  /** Coordenada actual del formulario para el mapa (null hasta fijarla). */
  readonly formCoordinate = computed<GymCoordinate | null>(() => {
    const { latitude, longitude } = this.formValue();
    return latitude != null && longitude != null ? { latitude, longitude } : null;
  });

  /** Recibe la coordenada elegida en el mapa y actualiza los campos numéricos. */
  onCoordinateChange(coordinate: GymCoordinate): void {
    this.form.patchValue({ latitude: coordinate.latitude, longitude: coordinate.longitude });
    this.scheduleReverseGeocode(coordinate);
  }

  /**
   * Geocodificación inversa con debounce: rellena dirección y ciudad solo
   * si el usuario no los ha editado manualmente (change gym-moderation-frontend).
   */
  private scheduleReverseGeocode(coordinate: GymCoordinate): void {
    clearTimeout(this.geocodeTimer);
    this.geocodeAbort?.abort();
    const abort = new AbortController();
    this.geocodeAbort = abort;
    this.geocodeTimer = setTimeout(async () => {
      const result = await this.geocoding.reverseGeocode(
        coordinate.latitude,
        coordinate.longitude,
        abort.signal,
      );
      if (this.destroyed || !result) return;
      const patch: Partial<{ address: string; city: string }> = {};
      if (this.form.controls.address.pristine) patch.address = result.address;
      if (this.form.controls.city.pristine) patch.city = result.city;
      if (Object.keys(patch).length > 0) this.form.patchValue(patch);
    }, 800);
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.geocodeAbort?.abort();
    clearTimeout(this.geocodeTimer);
    this.geocodeTimer = undefined;
  }

  constructor() {
    // Excepción documentada de `effect()` (change document-effect-state-sync-exception):
    // side-effect legítimo, escribe el `FormGroup` imperativo desde la señal async.
    effect(() => {
      const gym = this.editingGym();
      if (!gym) return;
      this.form.patchValue({
        name: gym.name,
        address: gym.address,
        city: gym.city,
        latitude: gym.coordinates.latitude,
        longitude: gym.coordinates.longitude,
      });
    });
  }

  async useMyLocation(): Promise<void> {
    // Guard de petición en vuelo: un segundo clic mientras hay una geolocalización
    // pendiente no dispara otra petición (el botón también queda deshabilitado).
    if (this.locating()) return;
    this.locating.set(true);
    try {
      const position = await this.geolocation.getCurrentPosition();
      if (this.destroyed) return;
      this.form.patchValue({ latitude: position.latitude, longitude: position.longitude });
    } catch {
      if (!this.destroyed) {
        this.snackBar.open('No se pudo obtener tu ubicación', 'Cerrar', { duration: 6000 });
      }
    } finally {
      this.locating.set(false);
    }
  }

  async onSubmit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, address, city, latitude, longitude } = this.form.getRawValue();
    // Las coordenadas son requeridas por el formulario; el early-return es una red
    // de seguridad ante valores ausentes (el `?? 0` anterior las enmascaraba como (0, 0)).
    if (latitude == null || longitude == null) {
      this.form.markAllAsTouched();
      return;
    }
    const editId = this.editId();
    const request: GymWriteRequest = {
      name: name ?? '',
      address: address ?? '',
      city: city ?? '',
      latitude,
      longitude,
    };
    this.submitting.set(true);
    try {
      if (editId) {
        await firstValueFrom(this.gymsService.updateGym(editId, request));
        this.snackBar.open('Gimnasio actualizado', 'Cerrar', { duration: 6000 });
        await this.router.navigate(['/admin']);
      } else {
        await firstValueFrom(this.gymsService.createGym(request));
        this.snackBar.open('Gimnasio creado, pendiente de aprobación', 'Cerrar', {
          duration: 6000,
        });
        await this.router.navigate(['/mios']);
      }
    } catch (e: unknown) {
      const message =
        (e as { error?: { detail?: string } })?.error?.detail ?? 'No se pudo guardar el gimnasio';
      this.snackBar.open(message, 'Cerrar', { duration: 6000 });
    } finally {
      this.submitting.set(false);
    }
  }
}
