import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';

import { ThemeService } from '../../service/theme.service';
import { environment } from '../../../environments/environment';

/**
 * Cabecera de la aplicación: marca, toggle de tema claro/oscuro y cierre de sesión.
 */
@Component({
  selector: 'app-header',
  standalone: true,
  imports: [MatButtonModule, MatToolbarModule, MatIconModule, MatTooltipModule],
  template: `
    <mat-toolbar class="app-header">
      <div class="brand">
        <mat-icon class="brand-icon" aria-hidden="true">stadia_controller</mat-icon>
        <span class="brand-name">Raids PKMN</span>
      </div>
      <div class="header-actions">
        <button
          mat-icon-button
          (click)="themeService.toggle()"
          [matTooltip]="themeService.theme() === 'dark' ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'"
          aria-label="Cambiar tema"
        >
          <mat-icon>{{ themeService.theme() === 'dark' ? 'light_mode' : 'dark_mode' }}</mat-icon>
        </button>
        <button
          mat-icon-button
          (click)="logout()"
          matTooltip="Cerrar sesión"
          aria-label="Cerrar sesión"
        >
          <mat-icon>logout</mat-icon>
        </button>
      </div>
    </mat-toolbar>
  `,
  styles: [`
    .app-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0 20px;
      background: var(--mat-sys-surface-container);
      box-shadow: var(--rp-elevation-1);
      position: sticky;
      top: 0;
      z-index: 10;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
    }
    .brand-icon {
      color: var(--mat-sys-primary);
      font-size: 28px;
      width: 28px;
      height: 28px;
    }
    .brand-name {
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