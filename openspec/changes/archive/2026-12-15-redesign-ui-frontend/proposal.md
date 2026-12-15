# Proposal

## Why

La UI actual usa Angular Material con el tema por defecto y componentes sin jerarquía visual ni retroalimentación interactiva: las tarjetas de gimnasio son planas, sin efecto al pasar el mouse ni al hacer click, y el resto de la interfaz se ve minimalista/plantilla. El usuario pidió una apariencia más pulida-profesional, moderna pero no minimalista, con efectos de hover/click en los gimnasios y mejora visual de todos los demás elementos, sin cambiar funcionalidad ni endpoints.

## What Changes

- Tema M3 personalizado (paleta de acento propia, no la default blue/magenta; tipografía y densidad ajustadas) aplicado en claro y oscuro.
- Tarjetas de gimnasio rediseñadas: layout en grid responsivo, efecto de elevación al pasar el mouse, feedback visual al hacer click (ripple + estado pressed), acento discreto del color de acento del tema (el modelo Gym no expone el color del equipo).
- Cabecera (header) más pulida: iconos Material en lugar de emojis, fondo elevado con sombra, tipografía consistente.
- Formulario de raid mejorado: botón principal con énfasis (filled), mapa integrado con sombra y radio, transición suave en el sprite del jefe al seleccionar, sección "texto generado" más elegante.
- Estados vacíos y de error con iconos Material y mejor presentación; estados de carga más integrados.
- Todo en CSS/SCSS sobre Angular Material 22, sin librerías nuevas ni cambios de funcionalidad, endpoints ni flujo de la app.

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `frontend`: se añade un requisito de retroalimentación visual interactiva (hover/click) en los elementos de gimnasio, y se modifica el requisito de listado para reflejar el layout en grid responsivo y el indicador de acento en las tarjetas.

## Impact

- Código de presentación del frontend Angular: `src/styles/theme.scss`, `src/styles/theme-light.scss`, `src/styles.css`, y los componentes `gyms`, `gym`, `header`, `pokemon-search` (templates y styles inline).
- Sin cambios en backend, API, dependencias ni modelos de datos.
- Validación manual con un usuario de pruebas de Keycloak (las credenciales no se registran en los artifacts) en ambos temas (claro/oscuro) y en móvil/escritorio.