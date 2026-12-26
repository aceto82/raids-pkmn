// Setup global de los tests unitarios (builder @angular/build:unit-test).
//
// jsdom no aplica los estilos globales de la app: los tokens del tema
// (--rp-accent, paletas de theme-fractal.scss) viven en :root y no se
// resuelven en los tests de componentes. Este setup inyecta los tokens de
// tema-fractal.scss que los componentes usan vía var(), replicando el tema
// claro (data-theme='light') para que getComputedStyle devuelva los colores
// esperados. Los tests que verifican colores así dependen de estos valores.
const THEME_TOKENS: Record<string, string> = {
  // Paleta clara (theme-fractal.scss, :root / html[data-theme='light'])
  '--rp-accent': '#611dd0',
  '--rp-accent-bright': '#8b5cf6',
};

function injectThemeTokens(): void {
  const style = document.createElement('style');
  style.textContent = `:root { ${Object.entries(THEME_TOKENS)
    .map(([token, value]) => `${token}: ${value};`)
    .join(' ')} }`;
  document.head.appendChild(style);
}

injectThemeTokens();
