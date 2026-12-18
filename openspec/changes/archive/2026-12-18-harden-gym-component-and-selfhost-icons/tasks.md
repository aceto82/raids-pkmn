# Tasks

## 1. Hardening de GymComponent

- [x] 1.1 Resetear la señal `publishing` al terminar la petición de `publish()` mediante `finalize` (éxito o error), para que el botón no quede bloqueado si la navegación a `/raids` fallara. Añadir test en `gym.component.spec.ts`: tras una publicación exitosa cuya navegación falla, el botón vuelve a su estado normal y permite reintentar. Verificación: `pnpm test` verde.
- [x] 1.2 Informar al usuario cuando la carga del catálogo de niveles falla: usar `levelsResource.error()` para mostrar un feedback visible (mensaje inline o snack-bar) en lugar de dejar el selector de nivel vacío sin aviso. Añadir test: ante el fallo de la petición se muestra el feedback. Verificación: `pnpm test` verde.
- [x] 1.3 Validar el formato `HH:MM` en `timeControl`: añadir `Validators.pattern(/^\d{2}:\d{2}$/)` como respaldo del `type="time"` nativo, mostrar el `mat-error` correspondiente en `gym.component.html` y hacer el parseo en `publish()` robusto para no convertir calladamente un valor inválido en `00:00`. Añadir test: una hora con formato inválido marca el campo como inválido y deshabilita "Generar formato" y "Publicar raid". Verificación: `pnpm test` verde.

## 2. Autohospedar los iconos Material

- [x] 2.1 Añadir la dependencia `@fontsource/material-symbols-outlined` e incluir su CSS en `styles` de `angular.json` (ambas configuraciones, build y development), siguiendo el mismo patrón que `@fontsource/inter`. Verificación: `pnpm install` actualiza el lockfile y `pnpm build` compila verde.
- [x] 2.2 Configurar `<mat-icon>` para usar la fuente Material Symbols Outlined autohospedada y eliminar el `<link>` a `fonts.googleapis.com` de `index.html`. Verificación: `pnpm build` verde; comprobación manual de que los iconos se renderizan y de que no hay petición alguna a `fonts.googleapis.com` (pestaña de red del navegador o `grep` de `index.html`).

## 3. Verificación de integración

- [x] 3.1 Ejecutar `pnpm format`, `pnpm lint`, `pnpm test` y `pnpm build` en `frontend/` y verificar que todos quedan en verde (Prettier con `printWidth: 100` y `singleQuote: true`).