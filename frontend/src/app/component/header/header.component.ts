import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';

import { RaidRealtimeService } from '../../service/raid-realtime.service';
import { ThemeService } from '../../service/theme.service';
import { environment } from '../../../environments/environment';

/**
 * Cabecera de la aplicación: logotipo, indicador de stream en tiempo real caído
 * (change harden-sse-event-handling), toggle de tema claro/oscuro y cierre de
 * sesión. Aplica el fondo "fractal-glass" del rediseño
 * (change ui-redesign-dark-hybrid) en ambos temas: halos violeta + tiras
 * verticales con backdrop-blur y mix-blend-overlay, reproducidos en CSS puro
 * contra los tokens de theme-fractal.scss.
 */
@Component({
  selector: 'app-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatButtonModule, MatToolbarModule, MatIconModule, MatTooltipModule, RouterLink],
  template: `
    <mat-toolbar class="app-header">
      <div class="brand" routerLink="/" title="Ir al inicio">
        <svg class="brand-logo" viewBox="0 0 64 64" role="img" aria-label="Raids PKMN">
          <defs>
            <linearGradient id="rp-logo-gradient" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stop-color="#8b5cf6" />
              <stop offset="1" stop-color="#611dd0" />
            </linearGradient>
          </defs>
          <rect width="64" height="64" rx="14" fill="url(#rp-logo-gradient)" />
          <text
            x="32"
            y="43"
            font-family="Inter, Roboto, Arial, sans-serif"
            font-size="28"
            font-weight="700"
            fill="#ffffff"
            text-anchor="middle"
          >
            RP
          </text>
        </svg>
        <span class="brand-name">Raids PKMN</span>
      </div>
      <div class="header-actions">
        @if (realtimeService.isOffline()) {
          <span
            class="connection-offline"
            role="status"
            matTooltip="Actualizaciones en tiempo real interrumpidas. Reintentando la conexión…"
            aria-label="Actualizaciones en tiempo real interrumpidas; se está reintentando la conexión"
          >
            <mat-icon>wifi_off</mat-icon>
          </span>
        }
        <button mat-icon-button routerLink="/" matTooltip="Inicio" aria-label="Inicio">
          <mat-icon>home</mat-icon>
        </button>
        <button
          mat-icon-button
          routerLink="/raids"
          matTooltip="Raids convocadas"
          aria-label="Raids convocadas"
        >
          <mat-icon>emoji_events</mat-icon>
        </button>
        <button
          mat-icon-button
          (click)="themeService.toggle()"
          [matTooltip]="
            themeService.theme() === 'dark' ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'
          "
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
  styles: [
    `
      .app-header {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 0 20px;
        background: var(--rp-header-bg);
        border-bottom: 1px solid var(--rp-outline);
        position: sticky;
        top: 0;
        z-index: 10;
        isolation: isolate;
      }
      .brand {
        display: flex;
        align-items: center;
        gap: 10px;
        position: relative;
        z-index: 1;
        cursor: pointer;
      }
      .brand-logo {
        width: 28px;
        height: 28px;
        display: block;
      }
      .brand-name {
        font-size: 1.25rem;
        font-weight: 700;
        letter-spacing: 0.5px;
      }
      .header-actions {
        display: flex;
        gap: 8px;
        position: relative;
        z-index: 1;
      }

      /* Indicador del stream de eventos caído (change harden-sse-event-handling). */
      .connection-offline {
        display: flex;
        align-items: center;
      }
      .connection-offline mat-icon {
        color: var(--mat-sys-on-surface-variant);
      }

      /* Fractal-glass: ::before aporta los halos violeta; ::after las tiras
       verticales con blur y gradiente en mix-blend-overlay, como las 13 tiras
       del diseño. Los tintes viven en tokens por tema. */
      .app-header::before {
        content: '';
        position: absolute;
        inset: 0;
        z-index: -1;
        background:
          radial-gradient(560px 280px at 72% -20%, var(--rp-halo-strong), transparent 70%),
          radial-gradient(420px 220px at 18% -30%, var(--rp-halo-soft), transparent 70%);
      }
      .app-header::after {
        content: '';
        position: absolute;
        inset: 0;
        z-index: -1;
        background:
          repeating-linear-gradient(90deg, var(--rp-strip) 0 54px, rgba(0, 0, 0, 0) 54px 110px),
          linear-gradient(
            100deg,
            rgba(255, 255, 255, 0.008) -20%,
            rgba(40, 40, 40, 0.093) 76%,
            rgba(255, 255, 255, 0.008) 124%
          );
        mix-blend-mode: overlay;
        -webkit-backdrop-filter: blur(16px) saturate(1.25);
        backdrop-filter: blur(16px) saturate(1.25);
      }

      /* Fallback para navegadores sin backdrop-filter: fondo sólido y sin tiras. */
      @supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
        .app-header {
          background: var(--rp-bg-2);
        }
        .app-header::after {
          display: none;
        }
      }

      /* Acento violeta en las acciones. */
      .header-actions mat-icon-button:hover mat-icon {
        color: var(--rp-accent-bright);
      }
    `,
  ],
})
export class HeaderComponent {
  themeService = inject(ThemeService);
  readonly realtimeService = inject(RaidRealtimeService);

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
