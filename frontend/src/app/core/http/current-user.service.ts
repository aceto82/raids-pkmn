import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, of } from 'rxjs';

import { environment } from '@env/environment';

/** Respuesta de `GET /api/v1/me`: identidad y roles del usuario autenticado. */
export interface CurrentUser {
  username: string;
  roles: string[];
}

/**
 * Identidad del usuario autenticado (change gym-moderation-frontend).
 *
 * Carga `GET /api/v1/me` al crearse y expone el resultado como signals; el
 * guard de rol y la navegación consultan este servicio para mostrar solo las
 * acciones del rol. Sin sesión (401 u otro error), el usuario queda
 * `undefined` y la carga se considera resuelta.
 */
@Injectable({ providedIn: 'root' })
export class CurrentUserService {
  private readonly http = inject(HttpClient);
  private readonly userSignal = signal<CurrentUser | undefined>(undefined);
  private readonly loadingSignal = signal(true);

  /** Se resuelve cuando la carga inicial termina (con o sin sesión). */
  readonly loaded: Promise<void>;

  constructor() {
    this.loaded = new Promise<void>((resolve) => {
      this.http
        .get<CurrentUser>(`${environment.backendUrl}/api/v1/me`)
        .pipe(catchError(() => of(undefined)))
        .subscribe({
          next: (user) => this.userSignal.set(user ?? undefined),
          complete: () => {
            this.loadingSignal.set(false);
            resolve();
          },
        });
    });
  }

  /** Usuario actual resuelto, o `undefined` si no hay sesión o aún carga. */
  readonly user = computed(() => this.userSignal());
  readonly username = computed(() => this.user()?.username);
  readonly roles = computed<readonly string[]>(() => this.user()?.roles ?? []);
  readonly isAdmin = computed(() => this.roles().includes('admin'));
  readonly loading = computed(() => this.loadingSignal());
}
