# Tasks

## 1. Tema y tokens compartidos

- [x] 1.1 Definir paleta M3 personalizada (primary índigo/azul profundo, tertiary teal) con `mat.define-palette` en `src/styles/theme.scss` y `src/styles/theme-light.scss`, manteniendo `light-dark()` y el mecanismo del `ThemeService`; verificar con `ng build` y alternando tema en la app que ambos modos aplican la nueva paleta
- [x] 1.2 Añadir variables CSS compartidas (radii, sombras/elevaciones, transiciones estándar) en `src/styles.css`; verificar que los componentes existentes las consumen sin regresiones visuales

## 2. Tarjetas de gimnasio (lista)

- [x] 2.1 Rediseñar `gyms.component.ts`: grid responsivo (`auto-fill, minmax(340px, 1fr)`), indicador de acento neutral en cada tarjeta, tipografía y espaciado refinados; verificar visualmente en viewport móvil (1 columna) y escritorio (2 columnas)
- [x] 2.2 Añadir efectos hover/click a las tarjetas: elevación + `translateY(-2px)` en hover (solo `@media (hover: hover)`), ripple/pulsación en click; verificar con un usuario de pruebas de Keycloak (credenciales fuera de los artifacts) pasando el mouse y haciendo click en una tarjeta

## 3. Header y navegación

- [x] 3.1 Rediseñar `header.component.ts`: iconos Material (sol/luna, logout) en lugar de emojis, fondo elevado con sombra, tipografía consistente; verificar en ambos temas que los iconos y el toggle de tema funcionan

## 4. Formulario de raid y mapa

- [x] 4.1 Mejorar `gym.component.ts`: botón "Generar formato" filled con color de acento, mapa con radio/sombra, sprite del jefe con transición suave al seleccionar, sección "texto generado" con fondo elevado y fuente monoespaciada; verificar el flujo completo (seleccionar jefe, generar, copiar) sin cambios de comportamiento
- [x] 4.2 Rediseñar estados vacío/error/carga de la lista y del formulario con iconos Material y presentación cuidada; verificar con una búsqueda sin coincidencias y (simulando error de red) el estado de error

## 5. Verificación integral

- [x] 5.1 Ejecutar la suite de tests existente (`ng test`) y `ng build` sin errores; verificar manualmente en tema claro y oscuro, móvil y escritorio, con un usuario de pruebas de Keycloak (credenciales fuera de los artifacts), que la app cumple los escenarios del delta de specs