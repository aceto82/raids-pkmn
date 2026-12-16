import { Injectable, signal } from '@angular/core';

export type Theme = 'light' | 'dark';

/**
 * Gestiona el tema claro/oscuro de la aplicación.
 *
 * El tema se aplica configurando la propiedad CSS `color-scheme` en la raíz del
 * documento: el tema de Angular Material (M3) define sus variables con la función
 * `light-dark()`, que resuelve el valor claro u oscuro según `color-scheme`.
 *
 * Respeta `prefers-color-scheme` al arranque y permite forzar el tema con el
 * botón del header.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {

  theme = signal<Theme>(this.initialTheme());

  constructor() {
    this.apply();
  }

  /**
   * Alterna entre tema claro y oscuro.
   */
  toggle(): void {
    this.theme.set(this.theme() === 'dark' ? 'light' : 'dark');
    this.apply();
  }

  /**
   * Fuerza un tema concreto.
   */
  set(theme: Theme): void {
    this.theme.set(theme);
    this.apply();
  }

  /**
   * Aplica el tema actual configurando `color-scheme` en la raíz del documento.
   */
  private apply(): void {
    if (typeof document !== 'undefined') {
      document.documentElement.style.colorScheme = this.theme();
      // Hook de scope para las paletas del tema fractal (theme-fractal.scss).
      document.documentElement.setAttribute('data-theme', this.theme());
    }
  }

  /**
   * Tema inicial: se respeta la preferencia del sistema (`prefers-color-scheme`).
   */
  private initialTheme(): Theme {
    if (typeof window !== 'undefined' && window.matchMedia) {
      return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    }
    return 'light';
  }
}
