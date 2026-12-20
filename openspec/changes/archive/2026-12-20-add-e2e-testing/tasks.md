# Tasks

## 1. Provisioning de Keycloak (stack de desarrollo)

- [x] 1.1 Spike: verificar el mecanismo de import de realm disponible en Keycloak 26 (`kc.sh import` vs. provisioning íntegramente por Admin REST) contra el stack de compose; criterio de cierre: con volúmenes nuevos, `docker compose up -d` deja el realm `raid-pkm-realm` y el cliente del backend creados sin configuración manual en consola (comprobable con `GET http://localhost:8181/realms/raid-pkm-realm` → 200)
- [x] 1.2 Crear `e2e/keycloak/realm-export.json` (realm + cliente del backend con sus redirect URIs y post-logout URIs, sin secretos) y cablear el servicio Keycloak de `docker-compose.yml` para que lo importe al arrancar; verificación: arranque sobre volúmenes nuevos deja realm y cliente listos y el flujo de login funciona sin pasos manuales; búsqueda de secretos en el export (`secret`, `password`) da cero coincidencias
- [x] 1.3 Script de provisioning por Admin REST (crear los dos usuarios de prueba y fijar el client secret desde variables de entorno) + `e2e/.env.e2e.example` documentando las variables requeridas sin valores reales; verificación: ejecutar el script contra un stack nuevo crea los usuarios y el secret (comprobable vía Admin API), y sin las variables de entorno falla con un mensaje claro que indica qué falta

## 2. Esqueleto del paquete `e2e/`

- [x] 2.1 Crear el paquete `e2e/` (`package.json` con `@playwright/test`, `playwright.config.ts` con las decisiones D2/D5, `global-setup.ts` que levanta compose y espera health checks, scripts `test`/`test:ui`/`report`/`e2e:down`) y las entradas de `.gitignore` (`e2e/.auth/`, `e2e/.env.e2e`, `playwright-report/`, `test-results/`); verificación: `pnpm install` en `e2e/` resuelve el lockfile y `pnpm exec playwright test --list` carga la configuración sin errores
- [x] 2.2 Implementar el proyecto `setup` de autenticación (login real por UI para cada usuario de prueba → `storageState` en `e2e/.auth/`) y los helpers de test (hora `HH:MM` dentro de la ventana con guarda de medianoche, búsqueda de gimnasio por nombre); verificación: contra el stack de desarrollo en ejecución, el proyecto `setup` completa el login de ambos usuarios y genera los archivos de estado

## 3. Suite inicial de flujos

- [x] 3.1 Spec de acceso sin sesión: verificar que abrir la aplicación sin estado redirige al flujo de login; verificación: el test pasa en local contra el stack de desarrollo
- [x] 3.2 Spec del flujo de gimnasio: buscar gimnasio → seleccionar → rellenar formulario → generar → leer el portapapeles (permisos `clipboard-read`/`clipboard-write`) y comparar con el formato esperado; verificación: el test pasa y el contenido del portapapeles coincide con el formato generado
- [x] 3.3 Spec del ciclo de vida de la raid: publicar (usuario principal) → aparece en `/raids` → confirmar → quitar confirmación (conteo) → borrar como creador, con limpieza por API al terminar; verificación: el test pasa y dos ejecuciones consecutivas sobre el mismo stack pasan sin limpieza manual
- [x] 3.4 Spec de tiempo real: el usuario secundario tiene la lista de raids abierta; el usuario principal publica una raid y la aparece en la lista del secundario sin recargar; verificación: el test pasa (con la espera de renderizado y timeout generoso acordados en D/Risks)
- [x] 3.5 Spec de permisos de borrado: el usuario secundario intenta borrar la raid del principal → 403 por API y el control de borrado no se muestra en la interfaz; verificación: el test pasa

## 4. Integración continua y documentación

- [x] 4.1 Crear `.github/workflows/e2e-ci.yml` con las convenciones de `frontend-ci` (push a `main` y PR, concurrency con cancelación, pnpm del campo `packageManager`, `--frozen-lockfile`, cachés de `~/.m2` y pnpm, `playwright install chromium --with-deps`) y subida del reporte HTML y traces como artefactos en fallos; verificación: el workflow se ejecuta en verde en una rama de prueba con el stack levantado por el propio workflow
- [x] 4.2 Actualizar el README: sección de pruebas end-to-end (prerrequisitos, `.env.e2e`, comandos de ejecución local y de CI) y actualizar "Qué falta" (el E2E deja de estar pendiente); verificación: revisión manual del README contra el comportamiento real de la suite