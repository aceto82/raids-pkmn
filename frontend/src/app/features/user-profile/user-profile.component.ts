import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { httpResource } from '@angular/common/http';
import {
  AbstractControl,
  FormControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatOptionModule } from '@angular/material/core';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { firstValueFrom } from 'rxjs';

import type {
  Team,
  UserProfile,
  UserProfileUpdateRequest,
} from '@features/user-profile/models/user-profile';
import { UserProfileService } from '@features/user-profile/user-profile.service';
import { ListStateComponent } from '@shared/ui/list-state/list-state.component';

/**
 * Rechaza una ciudad formada solo por espacios en blanco (la API la rechaza con
 * 400). El campo vacío es el estado «sin definir» del contrato de reemplazo
 * completo del backend, no un error: solo se rechaza un valor con espacios.
 */
function onlyBlank(control: AbstractControl): ValidationErrors | null {
  const value = control.value;
  return typeof value === 'string' && value.trim().length === 0 && value.length > 0
    ? { blank: true }
    : null;
}

/**
 * Perfil del usuario autenticado (change user-profile-frontend-and-header-nav).
 *
 * Precarga la ciudad de preferencia y el equipo desde `GET /api/v1/users/me`
 * y los guarda con `PATCH` como reemplazo completo de los dos campos: un campo
 * vacío o «sin definir» se envía como `null`, espejando el contrato del
 * backend (la primera edición crea el perfil, el resto lo actualiza).
 */
@Component({
  selector: 'app-user-profile',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatOptionModule,
    MatIconModule,
    ListStateComponent,
  ],
  templateUrl: './user-profile.component.html',
  styleUrl: './user-profile.component.scss',
})
export class UserProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly profileService = inject(UserProfileService);
  private readonly snackBar = inject(MatSnackBar);

  /** Equipos seleccionables; la opción «Sin definir» se maneja con `null`. */
  readonly teamOptions: readonly Team[] = ['red', 'yellow', 'blue'];

  /** Etiquetas legibles de cada equipo en el selector. */
  private static readonly TEAM_LABELS: Record<Team, string> = {
    red: 'Rojo',
    yellow: 'Amarillo',
    blue: 'Azul',
  };

  readonly teamLabel = (team: Team): string => UserProfileComponent.TEAM_LABELS[team];

  /**
   * Ciudad y equipo opcionales: el grupo es de reemplazo completo, así que no hay
   * `required`. La ciudad rechaza solo-espacios y más de 100 caracteres, espejando
   * la validación del backend; el equipo se acota por construcción al select.
   */
  readonly form = this.fb.group({
    preferredCity: new FormControl<string | null>('', [Validators.maxLength(100), onlyBlank]),
    team: new FormControl<Team | null>(null),
  });

  /**
   * Perfil propio (`GET /api/v1/users/me`): descriptor de petición para que
   * `httpResource()` lo materialice y lo cancele al destruir el componente.
   */
  private readonly profileResource = httpResource<UserProfile>(() =>
    this.profileService.profileRequest(),
  );

  /** Recurso resuelto con valor (nunca se lee `value()` en estado de error). */
  readonly profile = computed(() =>
    this.profileResource.hasValue() ? this.profileResource.value() : undefined,
  );

  /** Fallo en la carga del perfil (`undefined` mientras carga o si la consulta ok). */
  readonly loadError = computed(() => this.profileResource.error());

  readonly loading = computed(() => this.profileResource.isLoading());

  /** Guarda el perfil editado; `saving` evita el doble envío mientras hay un PATCH en vuelo. */
  readonly saving = signal(false);

  constructor() {
    // Excepción documentada de `effect()` (change document-effect-state-sync-exception):
    // side-effect legítimo, escribe el `FormGroup` imperativo desde la señal async.
    // Solo precarga cuando el recurso ya tiene valor: un perfil ausente o en error
    // no debe sobrescribir lo que el usuario haya tecleado.
    effect(() => {
      const profile = this.profile();
      if (!profile) return;
      this.form.patchValue({ preferredCity: profile.preferredCity, team: profile.team });
    });
  }

  /** Envío del formulario: marca los inválidos como tocados y, si son válidos, guarda. */
  async onSubmit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    await this.save();
  }

  private async save(): Promise<void> {
    if (this.saving()) return;
    const { preferredCity, team } = this.form.getRawValue();
    const request: UserProfileUpdateRequest = {
      preferredCity: preferredCity?.trim() || null,
      team: team ?? null,
    };
    this.saving.set(true);
    try {
      const saved = await firstValueFrom(this.profileService.updateProfile(request));
      // Re-sincroniza el formulario con lo persistido (p. ej. la ciudad con
      // espacios sobrantes recortada por el backend).
      this.form.patchValue({ preferredCity: saved.preferredCity, team: saved.team });
      this.snackBar.open('Perfil actualizado', 'Cerrar', { duration: 6000 });
    } catch {
      // El 401 lo gestiona el interceptor de autenticación (redirección al
      // login); aquí solo se informa y se conservan los valores introducidos.
      this.snackBar.open('No se pudo guardar el perfil', 'Cerrar', { duration: 6000 });
    } finally {
      this.saving.set(false);
    }
  }
}
