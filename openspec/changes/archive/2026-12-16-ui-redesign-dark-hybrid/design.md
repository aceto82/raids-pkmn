# Design

## Context

La app (ver `proposal.md`) tiene frontend Angular 22 + Angular Material M3 con tema claro/oscuro basado en `light-dark()` y `ThemeService` (alterna `color-scheme` en la raíz). Hoy: header con `mat-toolbar` plano, home con cuadrícula de tarjetas Material y formulario de raid con `mat-form-field`/`mat-select`/`mat-autocomplete`. La paleta M3 personalizada es índigo/teal (decisión D1 del change previo `redesign-ui-frontend`).

Referencias visuales (Figma, leídas vía MCP):

- Nodo `1:2` "Fractal Glassmorphism Header": fondo negro-violeta `#070316`, acento violeta `#611dd0`, 13 tiras verticales con `backdrop-blur` + `mix-blend-overlay` y gradientes, radios grandes (40px), hero tipográfico.
- Nodo `3003:734` "Raycast Store": estructura de página (nav, buscador, grilla de tarjetas 2 columnas), fondo casi negro `#05010d`/`#191919`, superficies en blanco-alpha (`#ffffff0d`, `#ffffff1a`), texto apagado (`#ffffff99`, `#ffffff66`), Inter, radios 6–20px, botones pill.
- Nodo `3003:3598` "Raycast Login": lenguaje de formulario (columna centrada, inputs oscuros con placeholder, botón primario claro con texto oscuro, botón secundario outline).

Los requisitos de comportamiento que no cambian viven en la spec `frontend` (búsqueda, acento de equipo, copiar coordenadas, retroalimentación hover/click, texto generado, toggle de tema).

## Goals / Non-Goals

**Goals:**

- Aplicar un lenguaje visual híbrido (estructura Raycast + acentos glass/violeta) a las tres superficies — header, home y formulario — en **ambos temas**.
- Derivar el tema claro del oscuro: misma estructura de tokens y mismo lenguaje (acento violeta, radios, Inter, glass), con la paleta clara obtenida invirtiendo las superposiciones (mismos alfas de overlay sobre base clara).
- Mantener Angular Material como base de componentes, re-estilándolo con CSS por tema.
- Preservar todo el comportamiento existente (rutas, formularios, copiado, feedback).

**Non-Goals:**

- No se cambian comportamientos, rutas, servicios ni backend.
- No se reemplaza Angular Material por otra librería ni se introduce Tailwind.
- No se agregan secciones nuevas (footer, paginación, "featured"): el diseño Raycast las tiene pero la app no las necesita.

## Decisions

- **D1 — Híbrido como referencia**: Raycast aporta el esqueleto (nav, buscador, grilla de tarjetas, formulario) porque mapea 1:1 con la estructura real de la app; el diseño glass aporta identidad (fondo fractal del header, acento violeta en marca/acciones/CTA). Alternativas considered: solo glass (no da sistema para home/formulario) o solo Raycast (queda plano y genérico).
- **D2 — Material como base, overrides CSS para dark**: los formularios usan `mat-form-field`, `mat-select`, `mat-autocomplete`, `mat-checkbox`; re-escribirlos a mano sería una reescritura grande y de alto riesgo. Se mantiene Material y se re-estilan con CSS custom properties y overrides scopeados bajo el selector del tema oscuro. Alternativa: soltar Material → descartada por costo/beneficio.
- **D3 — Lenguaje compartido, claro derivado del oscuro** (decisión del usuario; reemplaza al "dark-first con claro intacto" inicial): una única hoja de estilos define los tokens compartidos (Inter, radios, elevaciones, acento violeta, estructura fractal-glass) y dos paletas: `html[data-theme='dark']` (negro casi puro `#05010d`, superficies en blanco-alpha) y `html[data-theme='light']` derivada del oscuro invirtiendo las superposiciones (mismos alfas, base clara derivada del fondo oscuro, p. ej. `#f6f4fb`, superficies en negro-alpha). El acento violeta y los radios son idénticos en ambos temas; el glass del header se aplica en los dos con tintes adecuados al tema. El mecanismo de toggle existente (`color-scheme` + atributo `data-theme`) se conserva. Alternativa considered: dark-first con claro intacto → descartada por decisión explícita del usuario.
- **D4 — Fractal-glass en CSS puro**: las 13 tiras de blur del diseño se reproducen con `repeating-linear-gradient` + `backdrop-filter: blur()` + `mix-blend-overlay` sobre un fondo oscuro, en pseudoelementos del header. Alternativa: descargar los SVG de Figma → descartada: tamaño fijo, no tematizable, peor responsive.
- **D5 — Inter autoalojada**: se añade `@fontsource/inter` (paquete de fuentes, no librería de UI) para servir Inter sin peticiones externas ni problemas de CSP, con `font-display: swap` y fallback a Roboto/system. Alternativa: link a Google Fonts → descartada por dependencia externa y posible CSP.
- **D6 — Tokens compartidos + paletas por tema**: una hoja nueva (`styles/theme-fractal.scss`, importada desde `theme.scss`) define bajo `:root` los tokens compartidos (fuente Inter en los tokens tipográficos M3, radios 6/10/20px y pill, elevaciones, acento `#611dd0`/`#6d28d9`) y bajo `html[data-theme='dark']` / `html[data-theme='light']` las paletas de superficie/texto/fondo. Los overrides de Material (cards, form-fields, paneles, botones) se escriben una vez contra los tokens `--rp-*`, de modo que ambos temas los heredan automáticamente.
- **D7 — Logotipo propio con acento violeta**: se reemplaza el ícono `stadia_controller` de la marca por un logotipo propio (monograma SVG inline) con el acento violeta `#611dd0`, alineado con el nuevo lenguaje visual; se aplica en el header y se refleja en el favicon existente (iniciales "RP") solo en color de acento, sin tocar su requisito. Decisión confirmada por el usuario (resuelve la Open Question original).
- **D8 — Comportamiento y accesibilidad intactos**: búsqueda, copiar coordenadas, hover/click feedback y acento de color del equipo se conservan en el nuevo look (la spec `frontend` los exige). El texto apagado de Raycast se usa solo para texto secundario; texto principal y controles mantienen contraste adecuado sobre el fondo oscuro.

## Risks / Trade-offs

- [`backdrop-filter` costoso en dispositivos de gama baja] → limitar el área con blur al header y proveer fallback sólido/gradiente vía `@supports not (backdrop-filter: blur(1px))`.
- [Overrides de Material mal scopeados rompen un tema] → los overrides viven en la hoja fractal contra tokens `--rp-*` (sin selectores por tema) y solo las paletas se scopean por `data-theme`; verificar manualmente ambos temas tras el cambio.
- [Contraste insuficiente del texto blanco-alpha sobre fondo oscuro] → usar `#ffffff99`+ para texto legible y reservar `#ffffff66` solo para placeholders; revisar en build.
- [FOUT al cargar Inter] → `font-display: swap` con fallback Roboto/system; impacto mínimo.
- [El glass puede competir visualmente con el contenido del header] → mantener la opacidad de las tiras baja (como el diseño: rgba .008–.09) y el blur moderado.

## Migration Plan

Cambio solo de frontend: se despliega con el flujo existente (build de Angular + `deploy.sh`/docker). Rollback: revert del commit de estilos/componentes; no hay datos ni estado que migrar.

## Open Questions

(ninguna: la decisión sobre el logotipo se resolvió y quedó registrada en D7.)