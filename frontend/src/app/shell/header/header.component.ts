import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatMenuModule } from '@angular/material/menu';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';

import { CurrentUserService } from '@core/http/current-user.service';
import { RaidRealtimeService } from '@core/realtime/raid-realtime.service';
import { ThemeService } from '@core/theme/theme.service';
import { environment } from '@env/environment';

/**
 * Cabecera de la aplicación: logotipo, navegación principal (inicio y raids
 * convocadas), submenú de gimnasios para autenticados, toggle de tema claro/
 * oscuro y avatar de usuario con su submenú de perfil y cierre de sesión
 * (change user-profile-frontend-and-header-nav). Aplica el fondo "fractal-glass"
 * del rediseño (change ui-redesign-dark-hybrid) en ambos temas: halos violeta +
 * tiras verticales con backdrop-blur y mix-blend-overlay, reproducidos en CSS
 * puro contra los tokens de theme-fractal.scss.
 */
@Component({
  selector: 'app-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatMenuModule,
    MatToolbarModule,
    MatIconModule,
    MatTooltipModule,
    RouterLink,
  ],
  templateUrl: './header.component.html',
  styleUrl: './header.component.scss',
})
export class HeaderComponent {
  themeService = inject(ThemeService);
  readonly currentUser = inject(CurrentUserService);
  readonly realtimeService = inject(RaidRealtimeService);

  /**
   * Inicial del avatar: primera letra en mayúscula del nombre de usuario de la
   * sesión (change user-profile-frontend-and-header-nav). Sin usuario (sin
   * sesión o aún cargando) no hay inicial y el avatar no se muestra.
   */
  readonly avatarInitial = computed(() => {
    const username = this.currentUser.username();
    return username ? username.charAt(0).toUpperCase() : '';
  });

  /**
   * Cierra la sesión enviando un formulario POST oculto al endpoint de logout del
   * backend, que acepta únicamente POST (change higiene-menores-backend). La
   * navegación de primer nivel conserva la cadena de redirects del single
   * sign-out: el backend invalida la sesión y redirige al logout de Keycloak
   * (con id_token_hint), que devuelve al frontend vía post_logout_redirect_uri.
   */
  logout(): void {
    const form = document.createElement('form');
    form.method = 'post';
    form.action = `${environment.backendUrl}/logout`;
    form.style.display = 'none';
    document.body.appendChild(form);
    form.submit();
    form.remove();
  }
}
