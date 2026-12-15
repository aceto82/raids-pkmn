# Design

## Context

La UI actual (ver proposal.md - Why) usa Angular Material 22 con el tema M3 por defecto (`theme.scss` con `mat.$blue-palette` / `mat.$magenta-palette`, density 0). Los componentes son standalone con templates y styles inline: `gyms.component.ts` (lista de `mat-card` apiladas), `gym.component.ts` (formulario + iframe de mapa), `header.component.ts` (toolbar con emojis) y `pokemon-search.component.ts`. Existe un `ThemeService` que alterna `color-scheme` light/dark sobre `light-dark()` de Material. Restricciones: stack Angular 22 + Material, sin librerías nuevas, sin cambios de funcionalidad/endpoints, estilos en español como comentarios del código existente.

## Goals / Non-Goals

**Goals:**
- Tema M3 con identidad propia (paleta de acento, radii, elevaciones) coherente en claro y oscuro.
- Tarjetas de gimnasio interactivas: hover con elevación, click con ripple/pulsación, grid responsivo.
- Acabado "pulido-profesional": jerarquía tipográfica, espaciado consistente, iconos Material en vez de emojis decorativos en controles de UI.

**Non-Goals:**
- No se toca lógica de negocio, servicios, modelos, rutas ni endpoints.
- No se añade librería de animación (p. ej. Motion/Animate): se usa CSS puro.
- No se rediseña el texto generado ni el flujo de copiado al portapapeles.
- No se implementa SSR ni cambios de renderizado.

## Decisions

### D1: Paleta de acento personalizada vía `mat.theme()` en lugar de tokens sueltos
Se define una paleta M3 completa con `mat.define-palette` (azul profundo/eléctrico como primary, teal como terciario) en `theme.scss` y `theme-light.scss`, manteniendo el mecanismo `light-dark()` + `color-scheme` del `ThemeService`.
*Alternativa:* sobreescribir solo variables CSS (`--mat-sys-primary`, etc.). Descartada: frágil ante actualizaciones de Material y no genera los tonos derivados (container, on-container, etc.).

### D2: Efectos de las tarjetas de gimnasio con CSS puro sobre `mat-card`
- Hover: `transition` de `box-shadow` y `transform: translateY(-2px)` en la card.
- Click: `mat-ripple` ya incluido en `mat-card` cuando se usa como contenedor interactivo; se refuerza con `:active { transform: scale(0.99) }` o elevación reducida.
- Grid responsivo: `display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr))` en el contenedor de la lista (reemplaza el apilado actual).
*Alternativa:* `@angular/animations` para transiciones. Descartada por ser una dependencia extra para algo que CSS resuelve.

### D3: Acento de color del equipo con fallback neutral
Verificado: el modelo `Gym` (`models/gym.ts`) no incluye color de equipo (solo id, name, address, city, raidLevel, coordinates); ese color lo elige el usuario en el formulario. Por tanto el acento de la tarjeta usa el color de acento del tema (neutral), sin inventar campos en el modelo ni modificar el backend. El spec mantiene el "indicador visual discreto" satisfied por este acento neutral; si en el futuro el backend expone el equipo, se puede mapear color sin cambiar la estructura de la tarjeta.

### D4: Iconos Material en header y estados, eliminando emojis decorativos
Se usa `@angular/material/icon` (MatIcon) para: toggle de tema (sol/luna), logout, estados vacío/error, y acciones de las tarjetas. Los emojis del texto *generado* (💛💙❤🤍✨) se conservan intactos porque son parte del formato de salida que el usuario copia a WhatsApp/Discord.

### D5: Formulario y mapa
- Botón "Generar formato" pasa a `mat-raised-button` (filled) con el color de acento.
- Mapa: contenedor con `border-radius` mayor, sombra y `overflow: hidden`; el iframe se mantiene (OpenStreetMap embed).
- Sprite del jefe: transición de opacidad/scale al cambiar de selección (CSS, sin animación JS).
- Sección "texto generado": tarjeta con fondo elevado y `font-family` monoespaciada.

## Risks / Trade-offs

- [Paleta personalizada puede chocar con contraste WCAG en modo oscuro] → verificar pares on-surface/primary con herramientas de contraste; mantener `light-dark()` de Material como base.
- [Hover effects en pantallas táctiles pueden quedar "pegados"] → usar `@media (hover: hover)` para los efectos de hover; el click/ripple funciona en todo dispositivo.
- [El color de equipo puede no existir en el modelo Gym] → ver D3: fallback a acento neutral, sin tocar backend.
- [Estilos inline por componente pueden duplicarse] → los tokens compartidos (radii, sombras, transiciones) viven en `styles.css`/`theme.scss` como variables CSS; los componentes las consumen.

## Migration Plan

No hay migración de datos. Despliegue normal del frontend; rollback = revertir el commit de estilos. Verificación manual con un usuario de pruebas de Keycloak (las credenciales no se registran en los artifacts) en tema claro y oscuro, y en viewport móvil/escritorio.