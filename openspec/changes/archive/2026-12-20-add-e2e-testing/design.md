# Design

## Context

La aplicación tiene tres piezas que hoy solo se han verificado end-to-end de forma manual: backend Spring Boot 4 (API REST + SSE), frontend Angular 22 y Keycloak (flujo authorization code con sesión de servidor por cookie `JSESSIONID`, dominio `localhost`, `SameSite=Lax`, `HttpOnly`). Los tests por capa (backend 159, frontend 235) y sus CI existen; lo que falta es la red de seguridad de los flujos que cruzan las tres piezas. Ver proposal.md para la motivación.

Restricciones del entorno que condicionan el diseño:

- `openspec/config.yaml` prohíbe registrar credenciales (incluso de usuarios de prueba) en el repositorio y en los artifacts.
- No hay `package.json` ni workspace en la raíz del repo: backend se gestiona con Maven y frontend con pnpm de forma independiente.
- `docker-compose.yml` solo levanta infraestructura (Keycloak + sus dos PostgreSQL); los servidores de aplicación se arrancan a mano (`dev.sh`).
- El cliente de Keycloak se configura hoy manualmente en la consola (redirect URIs y post-logout URIs), según documenta el README.
- No existe estrategia de producción: `environment.prod.ts` es un placeholder documentado.

## Goals / Non-Goals

**Goals:**

- Suite E2E reproducible sobre el stack de desarrollo, ejecutable en local y en CI.
- Identidades de prueba provisionadas en tiempo de ejecución, sin secretos versionados.
- Suite inicial con dos usuarios que cubra los cinco flujos críticos definidos en la spec `e2e-testing`.
- Provisioning del realm en el stack de desarrollo, eliminando la configuración manual del cliente de Keycloak.
- CI con artefactos (reporte HTML y traces) en fallos.

**Non-Goals:**

- E2E contra entornos desplegados (solo se reserva el `baseURL` configurable; no se construye el pipeline de producción).
- Browsers distintos de Chromium en la primera iteración.
- Regresión visual y flujos secundarios (tema claro/oscuro, atajos de teclado).
- Cambios en código de aplicación (backend/frontend): los tests se apoyan en roles, labels y URLs existentes.

## Decisions

### D1. Ubicación: paquete `e2e/` independiente en la raíz

El paquete E2E vive en `e2e/` con su propio `package.json` y lockfile, gestionado con pnpm.

- **Por qué:** el E2E exercita el sistema completo (Keycloak + backend + frontend), no solo la app Angular; un paquete independiente mantiene el `package.json` de frontend acotado y encaja con el estilo del repo (una herramienta por concern). El lockfile propio garantiza determinismo.
- **Alternativas descartadas:** dentro de `frontend/` (semántica engañosa y crecimiento de un package.json hoy minimalista); workspace en la raíz (invasivo: exigiría `package.json` raíz y cambiaría la estructura y los CI existentes).

### D2. Arranque del stack: `globalSetup` + `webServer` sobre la infraestructura de desarrollo

`globalSetup` levanta `docker compose up -d` (idempotente) y espera los health checks de Keycloak y las bases de datos; Playwright `webServer` arranca después el backend (`./mvnw spring-boot:run`, espera `http://localhost:8080/actuator/health`) y el frontend (`pnpm start`, espera `http://localhost:4200`). `reuseExistingServer: !CI` permite reutilizar en local el stack ya levantado con `dev.sh`. El objetivo de las pruebas sale de `E2E_BASE_URL` (default `http://localhost:4200`).

- **Por qué:** reutiliza la configuración de desarrollo tal cual (puertos, `.env`, Flyway) y deja el coste de decisión en cero; el health endpoint público del backend y los health checks de compose ya existen.
- **Alternativa descartada:** stack totalmente contenedorizado (backend + frontend como imágenes). Está bloqueado por la ausencia de artefactos de producción: `environment.prod.ts` es un placeholder y `frontendUrl: ''` rompería el `returnUrl` del login. Se reconsiderará cuando se defina el despliegue; el `baseURL` configurable permite migrar sin tocar los tests.

### D3. Identidades: realm-export sin secretos + provisioning por Admin REST

El repo versiona un realm-export (realm, cliente del backend con sus redirect URIs y post-logout URIs) **sin secretos**. Un script de provisioning usa la Admin REST de Keycloak con las credenciales de admin (del `.env` existente) para: crear los dos usuarios de prueba, fijar sus contraseñas y fijar el client secret — todo desde variables de entorno (`.env.e2e` gitignoreado para las credenciales de usuarios; `KEYCLOAK_ADMIN_PASSWORD` y `KEYCLOAK_CLIENT_SECRET` ya viven en `.env`). El mecanismo de import del realm en Keycloak 26 (`kc.sh import` vs. script por Admin REST) se verificará al implementar; el diseño no depende de cuál.

- **Por qué:** la regla del proyecto prohíbe secretos versionados; el export deja de requerir configuración manual en consola (hoy documentada en el README) y hace el stack reproducible en CI. El client secret queda coherente porque el script y el backend leen la misma variable de entorno.
- **Alternativa descartada:** configuración manual en consola (estado actual): no es reproducible en CI y es un paso perdido para cualquier dev nuevo.

### D4. Autenticación de los tests: login real por UI + `storageState`

Un proyecto `setup` de Playwright hace el login real por UI (frontend → redirección a Keycloak → formulario → callback → vuelta al frontend) para cada usuario de prueba y guarda el `storageState` en `e2e/.auth/` (gitignoreado). El proyecto `chromium` lo consume con `dependencies: ['setup']`, de modo que el estado se regenera en cada ejecución.

- **Por qué:** el flujo authorization code no se puede automatizar sin browser; el login por UI verifica además el flujo real. La cookie `JSESSIONID` es de dominio `localhost` (los puertos no importan para cookies), así que el estado guardado sirve para las XHR de `:4200` hacia `:8080` — el mismo camino same-site que ya recorre `credentialsInterceptor` en producción.
- **Detalle:** dos usuarios (`usuario principal` y `usuario secundario`, nominativamente en los artifacts; los valores viven solo en env). El principal ejecuta los flujos de publicación/borrado; el secundario participa en el test de tiempo real y en el test de permisos.

### D5. Modelo de ejecución

Chromium únicamente; `workers: 1`; `retries: 2` en CI; `trace: 'on-first-retry'`; `video` y `screenshot: 'retain-on-failure'`; reporters `list` + `html`. El contexto concede los permisos `clipboard-read` y `clipboard-write` (el flujo de copiar lo necesita).

- **Por qué:** un solo worker evita interferencias entre tests que comparten usuario autenticado (límite de 20 raids activas, eventos SSE que llegan a todas las conexiones del usuario). Paralelizar sería posible con usuarios aislados por worker, pero no aporta en una suite de esta tamaño.

### D6. Datos de prueba

- Gimnasios y niveles: el seed Flyway es determinista (uuid5), los tests buscan por nombre.
- Catálogo Pokémon: la búsqueda es determinista con términos estables; el refresco de PokeAPI se desactiva con `POKEMON_API_REFRESH_ON_STARTUP=false` (Spring lo bindea por relaxed binding aunque el `application.yml` no tenga placeholder — cero cambios de configuración).
- Raids: las creadas por los tests se eliminan por API al terminar cada spec (higiene). No hay riesgo de acumulación entre runs: el límite de 20 solo cuenta raids con `raidTime > now - 20min` y la retención las borra a las 24 h.
- Hora del formulario: un helper calcula `ahora + 10min` en formato `HH:MM` (dentro de la ventana `[ahora, ahora+3h]` que valida el servidor); si el cálculo cruza medianoche, se acota a `23:59`.

### D7. Selectores sin tocar la aplicación

Los tests se apoyan en roles, labels y textos existentes (los controles Material ya exponen `aria-label` en el header y los campos del formulario tienen labels). No se añaden `data-testid` en la primera iteración; si algún selector resulta frágil en la práctica, se añade el test id puntual como cambio mínimo posterior.

### D8. Integración continua

Workflow nuevo `e2e-ci.yml` con las convenciones de `frontend-ci.yml`: push a `main` y pull requests, `concurrency` con cancelación, pnpm según el campo `packageManager`, `--frozen-lockfile`, cachés de `~/.m2` (el backend se arranca con `mvnw`) y de pnpm. Pasos: checkout → toolchain → instalaciones (e2e y frontend) → `playwright install chromium --with-deps` → ejecución de la suite (globalSetup y webServer levantan el stack) → subida del reporte HTML y los traces como artefactos en fallos. Cadencia: cada PR (estimación ~4–6 min por run); si llegara a estorbar, bajar a nightly no requiere cambios en los tests.

## Risks / Trade-offs

- **[Flake de medianoche]** El formulario envía `HH:MM` de hoy y el servidor valida `[ahora, ahora+3h]`; un run lanzado a medianoche exacta podría calcular una hora inválida. → El helper acota el cálculo (D6); el riesgo residual es marginal.
- **[Carrera del test SSE]** Si el `EventSource` del usuario secundario aún no está abierto cuando el principal publica, se pierde el evento (el resync solo ocurre al reconectar). → El stream se abre en el bootstrap del servicio de tiempo real; el test espera a que la página esté renderizada y usa `expect().toBeVisible()` con timeout generoso. El header solo tiene indicador de *offline*, no de "conectado": si la carrera llegara a molestar, se añadiría un hook mínimo en la app (fuera del alcance de esta iteración).
- **[Arranque de Keycloak en CI (~60–90 s)]** → `concurrency` con cancelación y caché de imágenes; aceptable para una suite pequeña. La degradación a nightly está reservada (D8).
- **[Selectores frágiles sin `data-testid`]** → roles/labels de Material; test ids puntuales solo si aparece fragilidad real (D7).
- **[Mecanismo de import de Keycloak 26 sin verificar]** → primera tarea de implementación es un spike corto; el fallback es provisionar el realm íntegramente por Admin REST, lo que no cambia la spec ni el resto del diseño.
- **[Estado de sesión ligado a `localhost`]** Si el `baseURL` apunta a otro dominio, el `storageState` debe regenerarse para ese objetivo; el proyecto `setup` ya lo hace en cada ejecución.

## Migration Plan

Cambios aditivos: paquete nuevo `e2e/`, workflow nuevo y entradas en `.gitignore`. El único cambio sobre lo existente es el comando del servicio Keycloak en `docker-compose.yml` (import del realm al arrancar). Rollback: quitar el import del comando de compose deja el stack en el estado actual (realm configurado manualmente, como hoy). No hay migración de datos ni impacto en los CI existentes. La documentación (README: sección E2E y "Qué falta") se actualiza en la misma iteración.

## Open Questions

- Mecanismo exacto de import del realm en Keycloak 26 (`kc.sh import` vs. Admin REST): se resuelve al implementar con un spike; no cambia specs ni approche.
- Si con el tiempo conviene añadir `data-testid` a elementos concretos: se decidirá con evidencia de fragilidad, sin bloquear nada de esta iteración.