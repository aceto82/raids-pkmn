# Proposal

## Why

La UI actual usa el estilo Material por defecto con una paleta índigo/teal personalizada, lo que le da un aspecto genérico y sin identidad propia. Se seleccionaron dos diseños de Figma como referencia visual: un header "Fractal Glassmorphism" (acento violeta sobre negro, blur y gradientes) y las páginas web de Raycast (estructura de nav, búsqueda, grillas de tarjetas y formulario oscuros). El objetivo es elevar el lenguaje visual del **tema oscuro** de la app sin cambiar su comportamiento ni tocar el tema claro.

## What Changes

- Rediseño del lenguaje visual del tema oscuro como **híbrido**: estructura de Raycast (nav, buscador, grilla de tarjetas, lenguaje de formulario) + acentos fractal-glass y violeta del diseño glassmorphism (header/hero).
- **Header**: fondo fractal-glass reproducido en CSS (gradientes + `backdrop-filter`), acento violeta en marca y acciones; se conserva el comportamiento sticky/responsive, el toggle de tema y el logout.
- **Home (gimnasios)**: buscador y tarjetas restiladas al lenguaje Raycast (superficies oscuras en blanco-alpha, radios 10–20px, texto apagado); se conservan búsqueda, acento de color del equipo, retroalimentación hover/click y copiar coordenadas.
- **Formulario de raid**: inputs, labels y botones siguiendo el lenguaje del formulario de login de Raycast (inputs oscuros con placeholder, botón primario claro con texto oscuro, botón secundario outline); el comportamiento del formulario y el texto generado no cambian.
- **Lenguaje compartido, claro derivado del oscuro**: ambos temas comparten el mismo sistema visual (acento violeta, radios, tipografía, estructura fractal-glass). El tema claro se deriva del oscuro invirtiendo las superposiciones (mismos alfas de overlay sobre base clara) y conservando el acento y los radios; ya no existe un "claro intacto" anterior.
- **Tipografía**: Inter en ambos temas (los diseños de referencia la usan; hoy es Roboto).
- Sin cambios breaking en comportamiento, API, datos ni rutas.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `frontend`: se añade el requisito del lenguaje visual del tema oscuro (híbrido Raycast + glass/violeta, dark-first). Los requisitos visuales existentes (acento de color del equipo, retroalimentación hover/click, presentación cuidada de "sin resultados") deben seguir cumpliéndose en el nuevo look.

## Impact

- **Frontend**: `component/header/header.component.ts`, `component/gyms/gyms.component.ts`, `component/gym/gym.component.ts`, `component/pokemon-search/pokemon-search.component.ts`, `styles/theme.scss`, `styles.css`, y una hoja de estilos fractal compartida (tokens + paletas clara/oscura + glass) con overrides de Material por tema.
- **Backend**: sin cambios.
- **Dependencias**: sin nuevas librerías de UI (se mantiene Angular Material como base; se re-estila con CSS). La tipografía Inter se carga vía CSS/font, sin framework adicional (no Tailwind).
- **Assets**: el fondo fractal-glass se reproduce en CSS (gradientes + blur), no como imagen, para ser tematizable y responsive; no se requieren assets externos.