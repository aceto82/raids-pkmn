# Tasks

## 1. Estructura de la tarjeta

- [x] 1.1 Re-estructurar el template y los styles de la tarjeta de gimnasio en `gyms.component.ts` según la variante B del diseño (fila 1: ícono 32px + título semibold + botón "Seleccionar" con `--rp-surface-strong` y radio 6px; fila 2: dirección como descripción; fila 3: métricas con ciudad, coordenadas y botón pill "Copiar coords"), usando los tokens `--rp-*` existentes; verificar con `pnpm build` sin errores y capturas headless de la tarjeta en dark y en light.

## 2. Comportamiento y verificación

- [x] 2.1 Verificar que se conservan las interacciones: búsqueda, selección por click en la tarjeta y por botón, copiar coordenadas al portapapeles, retroalimentación hover/click y estado "sin resultados"; ejecutar `pnpm test` (debe pasar) y validar los flujos manualmente en ambos temas con el usuario de pruebas de Keycloak (sin registrar credenciales en el repositorio ni en el change).

## Workflow follow-up

- Archivar el change con `openspec archive redesign-gym-card-fractal` cuando la implementación y la verificación estén completas.