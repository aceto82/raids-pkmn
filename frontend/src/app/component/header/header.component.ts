import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';

import { ThemeService } from '../../service/theme.service';
import { environment } from '../../../environments/environment';

/**
 * Cabecera de la aplicación: marca, toggle de tema claro/oscuro y cierre de sesión.
 */
@Component({
  selector: 'app-header',
  standalone: true,
  imports: [MatButtonModule, MatToolbarModule],
  template: `
    <mat-toolbar class="app-header">
      <span class="brand">Raids PKMN</span>
      <div class="header-actions">
        <button mat-button (click)="themeService.toggle()" [attr.title]="'Cambiar tema'">
          {{ themeService.theme() === 'dark' ? '☀️ Claro' : '🌙 Oscuro' }}
        </button>
        <button mat-button (click)="logout()">Cerrar sesión</button>
      </div>
    </mat-toolbar>
  `,
  styles: [`
    .app-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0 20px;
    }
    .brand {
      font-size: 1.25rem;
      font-weight: 700;
      letter-spacing: 0.5px;
    }
    .header-actions {
      display: flex;
      gap: 8px;
    }
  `],
})
export class HeaderComponent {
  themeService = inject(ThemeService);

  /**
   * Cierra la sesión llamando al endpoint de logout del backend. El backend
   * invalida la sesión local y redirige al logout de Keycloak (single sign-out).
   */
  logout(): void {
    window.location.href = `${environment.backendUrl}/logout`;
  }
}
