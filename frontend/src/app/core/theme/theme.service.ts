import { DestroyRef, Injectable, effect, inject, signal } from '@angular/core';

export type Theme = 'light' | 'dark';

/** Clave de `localStorage` donde se persiste la elección de tema del usuario. */
const THEME_STORAGE_KEY = 'raids-pkmn-theme';

/**
 * Gestiona el tema claro/oscuro de la aplicación.
 *
 * El tema se aplica configurando la propiedad CSS `color-scheme` en la raíz del
 * documento: el tema de Angular Material (M3) define sus variables con la función
 * `light-dark()`, que resuelve el valor claro u oscuro según `color-scheme`.
 *
 * La aplicación al documento vive en un único `effect()` sobre la señal `theme`
 * (side-effect legítimo documentado en `AGENTS.md`): `toggle()`/`set()` solo
 * actualizan la señal y persisten la elección.
 *
 * Prioridad del tema inicial: una elección guardada en `localStorage`
 * (`raids-pkmn-theme`) tiene prioridad sobre la preferencia del sistema
 * (`prefers-color-scheme`). Mientras no haya elección guardada, el servicio
 * sigue los cambios del sistema; en cuanto el usuario elige un tema, se guarda
 * y el seguimiento del sistema se detiene. Si `localStorage` no está disponible
 * (p. ej. modo privado), la aplicación sigue funcionando en memoria.
 */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');

  theme = signal<Theme>(this.initialTheme());

  constructor() {
    const destroyRef = inject(DestroyRef);

    // Único punto de aplicación del tema al documento (side-effect legítimo).
    effect(() => this.apply(this.theme()));

    // Seguir la preferencia del sistema; el handler decide si aplica según la
    // clave guardada (una elección del usuario detiene el seguimiento).
    const handleSystemChange = (): void => {
      if (this.readStored() === null) {
        this.theme.set(this.systemTheme());
      }
    };
    this.mediaQuery.addEventListener('change', handleSystemChange);
    destroyRef.onDestroy(() => this.mediaQuery.removeEventListener('change', handleSystemChange));
  }

  /**
   * Alterna entre tema claro y oscuro, persistiendo la elección.
   */
  toggle(): void {
    this.set(this.theme() === 'dark' ? 'light' : 'dark');
  }

  /**
   * Fuerza un tema concreto y persiste la elección.
   */
  set(theme: Theme): void {
    this.writeStored(theme);
    this.theme.set(theme);
  }

  /**
   * Tema inicial: la elección guardada tiene prioridad sobre la preferencia
   * del sistema; si no hay ninguna, se respecta `prefers-color-scheme`.
   */
  private initialTheme(): Theme {
    return this.readStored() ?? this.systemTheme();
  }

  /**
   * Tema según la preferencia del sistema (`prefers-color-scheme: dark`).
   */
  private systemTheme(): Theme {
    return this.mediaQuery.matches ? 'dark' : 'light';
  }

  /**
   * Lee la elección guardada; `null` si no existe, es inválida o `localStorage`
   * no está disponible (la aplicación entonces sigue en memoria).
   */
  private readStored(): Theme | null {
    try {
      const stored = localStorage.getItem(THEME_STORAGE_KEY);
      return stored === 'light' || stored === 'dark' ? stored : null;
    } catch {
      return null;
    }
  }

  /**
   * Persiste la elección; un fallo de `localStorage` (modo privado, cuota) no
   * debe romper la aplicación: la elección vive solo en memoria.
   */
  private writeStored(theme: Theme): void {
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // Sin persistencia disponible: seguimos en memoria.
    }
  }

  /**
   * Aplica el tema configurando `color-scheme` en la raíz del documento.
   */
  private apply(theme: Theme): void {
    if (typeof document !== 'undefined') {
      document.documentElement.style.colorScheme = theme;
      // Hook de scope para las paletas del tema fractal (theme-fractal.scss).
      document.documentElement.setAttribute('data-theme', theme);
    }
  }
}
