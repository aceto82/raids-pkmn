# Tasks

## 1. Fundaciones del tema fractal

- [x] 1.1 Añadir `@fontsource/inter` como dependencia y cargar Inter con `font-display: swap` y fallback a Roboto/system en ambos temas; verificar con `pnpm build` sin errores y que el `font-family` computado del body arranca con Inter (inspección headless).
- [x] 1.2 Crear `styles/theme-fractal.scss` con los tokens compartidos (Inter en los tokens tipográficos M3, radios 6/10/20px y pill, elevaciones, acento violeta `#611dd0`/`#6d28d9`) y las dos paletas: `html[data-theme='dark']` (negro casi puro `#05010d`, superficies en blanco-alpha, texto apagado) y `html[data-theme='light']` derivada del oscuro invirtiendo las superposiciones (mismos alfas, base clara derivada p. ej. `#f6f4fb`, superficies en negro-alpha); importarlo desde `theme.scss` y re-agregar el atributo `data-theme` en `ThemeService`; verificar que compila y que ambos temas renderizan desde los tokens (build + inspección visual).

## 2. Header

- [x] 2.1 Re-estilar `header.component.ts`: fondo fractal-glass en ambos temas (tiras con `repeating-linear-gradient` + `backdrop-filter` + `mix-blend-overlay` y tinte violeta, fallback sólido vía `@supports`), logotipo propio (monograma "RP" SVG inline) con acento violeta y favicon actualizado al color de acento; conservar sticky, responsive, toggle de tema y logout; verificar con capturas en ambos temas.

## 3. Home (gimnasios)

- [x] 3.1 Re-estilar el buscador y las tarjetas de `gyms.component.ts` contra los tokens `--rp-*` (superficies semitransparentes, radios redondeados, texto secundario apagado, botón copiar coordenadas pill/outline) de modo que funcionen en ambos temas; conservar búsqueda, acento de color del equipo y retroalimentación hover/click; verificar que `pnpm test` pasa y que el estado "sin resultados" sigue con presentación cuidada en ambos temas.

## 4. Formulario de raid

- [x] 4.1 Re-estilar `gym.component.ts` (y `pokemon-search.component.ts`) con overrides de Material contra los tokens `--rp-*`: inputs con placeholder visible, labels legibles, botón primario de alto contraste (claro con texto oscuro en dark; violeta con texto blanco en light) y secundario outline; conservar mapa, sprite del jefe, toggles y validaciones; verificar que los tests existentes pasan y que el formulario fluye de extremo a extremo en ambos temas.

## 5. Integración y verificación

- [x] 5.1 Ejecutar `pnpm test` y `pnpm build` completos; pedir al usuario el usuario y contraseña de pruebas de Keycloak y verificar manualmente los cuatro flujos en oscuro y en claro (home+búsqueda, selección de gimnasio, formulario+texto generado, copiar al portapapeles), confirmando que el claro deriva del oscuro con el mismo lenguaje visual.

## Workflow follow-up

- Archivar el change con `openspec archive ui-redesign-dark-hybrid` cuando la implementación y la verificación estén completas.