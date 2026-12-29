# Design

## Context

Ver `proposal.md` (motivo). Estado actual relevante:

- `docker-compose.yml` solo levanta infraestructura de desarrollo (Keycloak
  26.8.0 + 2× PostgreSQL 18) con el realm importado desde
  `e2e/keycloak/` y el login theme montado; no hay Dockerfiles ni
  `.dockerignore`.
- El backend ya produce fat jar (`spring-boot-maven-plugin`) y toda su
  configuración es por variables de entorno (`RAIDS_DB_*`, `KEYCLOAK_*`,
  `APP_SECURITY_*`) en un único `application.yml`; `KEYCLOAK_AUTH_URL` se usa
  hoy para autorización, token, user-info, JWK y logout.
- `environment.prod.ts` es un placeholder (`backendUrl: ''`,
  `frontendUrl: ''`) y el build de producción lo valida CI.
- El secreto del cliente de Keycloak no va en el export versionado: lo fija
  `e2e/scripts/provision-keycloak.mjs` (que además crea usuarios de prueba).
- La sesión es por cookie (`SameSite=Lax`, credenciales) y el modelo CSRF/CORS
  está documentado en `KeycloakSecurityConfig`; ambos presuponen same-origin.

## Goals / Non-Goals

**Goals:**

- Stack de producción reproducible en un solo host: `docker compose -f
  docker-compose.yml -f docker-compose.prod.yml up -d`.
- Same-origin tras nginx: sesión, OAuth2 y SSE sin CORS y sin cambios de
  comportamiento de la aplicación.
- Arranque sin pasos manuales: realm importado + provisioning idempotente.
- Dockerfiles validados en CI en cada push/PR.

**Non-Goals:**

- Terminación TLS (certificados, `KC_HOSTNAME_STRICT`, HSTS): se asume que el
  origen público es HTTP en este cambio y que TLS se añadirá delante.
- Publicación de imágenes a un registro (GHCR u otro) y despliegue
  automatizado a un servidor.
- Escalado multi-instancia (SSE in-memory, jobs de limpieza) y cambios en
  dominio, API o pantallas.
- Reemplazar el compose de desarrollo: `docker-compose.yml` no cambia.

## Decisions

### D1. Topología same-origin con nginx como único punto de entrada

nginx sirve la SPA y proxea:

| Ruta | Destino |
|---|---|
| `/` (SPA, `try_files` → `index.html`) | estático |
| `/api/**`, `/oauth2/**`, `/logout` | `backend:8080` |
| `/realms/**` | `keycloak:8181` |

Solo se publica el puerto de nginx. `backendUrl` queda relativo y
`frontendUrl` es el origen público absoluto. La alternativa de orígenes
separados (API y Keycloak en dominios propios) se descartó: reabriría CORS,
CSRF y la validación de `ReturnUrlFilter` sin beneficio en un host único.

Para el stream SSE (`/api/v1/raids/stream`) nginx desactiva buffering y
caché y usa un `proxy_read_timeout` de larga duración, igual que el cliente
`EventSource` espera una conexión persistente.

### D2. Compose: base + override, sin duplicar infraestructura

`docker-compose.yml` queda intacto como base. `docker-compose.prod.yml`
añade `backend`, `frontend` y `keycloak-provision`, y sobrescribe solo lo
necesario: puertos de Postgres/Keycloak a `[]` (no publicados), `restart:
unless-stopped` en Keycloak y variables de producción. Las variables
obligatorias usan la sintaxis `${VAR:?mensaje}` para fallar antes de arrancar
si falta alguna. Los volúmenes nombrados se reutilizan de la base: el
provisioning idempotente (D3) reconcilia el realm si el stack ya existía en
desarrollo.

### D3. Provisioning de producción separado del de E2E

Un script nuevo, `keycloak/provisioning/provision-keycloak-prod.mjs`, corre
como servicio one-shot (`restart: "no"`, `depends_on: keycloak` sano) y usa la
Admin API de Keycloak para fijar, de forma idempotente: secreto del cliente,
`redirectUris` (`<APP_PUBLIC_URL>/oauth2/callback`), `webOrigins` y
`post.logout.redirect.uris` (`APP_PUBLIC_URL`). No crea usuarios ni roles: el
export ya trae realm, roles, registro y tema. Si Keycloak no responde tras
reintentos, el job sale con error y el backend no arranca
(`depends_on: condition: service_completed_successfully`).

Se descartó reutilizar `e2e/scripts/provision-keycloak.mjs` con flags: mezcla
lógica de pruebas (usuarios, roles de prueba) con producción. La imagen del
job es `node:24-alpine` directamente en Compose, sin Dockerfile propio.

### D4. Split-horizon de Keycloak: URIs públicas e internas separadas

El problema: la URI de autorización debe ser resoluble por el navegador
(origen público), pero token/user-info/JWK los consume el backend desde su
contenedor, donde `keycloak:8181` sí es alcanzable y el origen público
podría no serlo. Por eso `application.yml` separa:

- `authorization-uri` y `logout-uri` desde `KEYCLOAK_AUTH_URL` (origen
  público).
- `token-uri`, `user-info-uri` y `jwk-set-uri` desde `KEYCLOAK_INTERNAL_URL`,
  con fallback a `KEYCLOAK_AUTH_URL` (desarrollo: `http://localhost:8181`
  sirve para ambos).

El override fija `KEYCLOAK_AUTH_URL=${APP_PUBLIC_URL}` y
`KEYCLOAK_INTERNAL_URL=http://keycloak:8181`. `KC_HTTP_ENABLED` se mantiene
(la red interna es HTTP) y `KC_HOSTNAME_STRICT` sigue relajado hasta que TLS
termine la validación de hostname.

### D5. Dockerfiles

**Backend** (`backend/Dockerfile`): etapa `maven` que compila con
`./mvnw -B -ntp package -DskipTests` (los tests ya los gatea `backend-ci`;
algunos necesitan Docker) y etapa `eclipse-temurin:21-jre-alpine` con usuario
no root, `curl` para el `HEALTHCHECK` sobre `/actuator/health` y `EXPOSE
8080`.

**Frontend** (`frontend/Dockerfile`): etapa `node:24-alpine` con pnpm según
`packageManager` (`pnpm install --frozen-lockfile`, `pnpm build`), inyectando
el build-arg `FRONTEND_URL` en `environment.prod.ts` antes del build
(`backendUrl` permanece `''`). Etapa final
`nginxinc/nginx-unprivileged:1.27-alpine` escuchando en 8080 (no root) con el
`dist/` y la configuración de nginx (D1). El override mapea
`${APP_HTTP_PORT:-80}:8080`.

`.dockerignore` en ambos directorios (`target/`, `node_modules/`, `dist/`,
`.angular/`, `.idea/`, `.git/`).

### D6. CI: build sin publicar

Workflow nuevo `.github/workflows/docker-build-ci.yml` (push a `main` +
pull_request, `concurrency` con cancelación): construye la imagen del backend
y la del frontend (con un `FRONTEND_URL` de ejemplo) con `docker build`
plano, sin `docker push`. No se añade `docker/setup-buildx-action` ni caché:
el coste es aceptable y el objetivo es validar los Dockerfiles, no optimizar
el build.

## Risks / Trade-offs

- [Split-horizon mal resuelto] → Mitigation: D4 separa las URIs por tipo y el
  override fija ambas explícitamente.
- [SSE cortado por nginx] → Mitigation: buffering off + timeout largo (D1);
  se verifica en la tarea de validación manual del stack.
- [Provisioning contra Keycloak no listo] → Mitigation: reintentos con error
  visible y `service_completed_successfully` bloqueando al backend (D3).
- [Volúmenes compartidos dev/prod] → Mitigation: import de realm no
  destructivo + provisioning idempotente; documentado en el README.
- [Inyección de `FRONTEND_URL` por sustitución en el Dockerfile frágil] →
  Mitigation: el workflow de CI construye la imagen del frontend en cada PR.
- [`KC_HOSTNAME_STRICT=false` en producción] → Mitigation: riesgo aceptado
  hasta añadir TLS; registrado como pregunta abierta.

## Migration Plan

No hay migración de datos: el cambio es puramente aditivo (archivos nuevos +
override). Despliegue: copiar `.env.example` a `.env`, fijar `APP_PUBLIC_URL`
y los secretos, y levantar con `-f docker-compose.yml -f
docker-compose.prod.yml up -d --build`. Rollback: detener el stack con el
override y volver a `docker compose up -d` (la base no se tocó).

## Open Questions

- Terminación TLS: certificados, `KC_HOSTNAME_STRICT=true`, HSTS y
  redirección HTTP→HTTPS quedan para un cambio posterior.
- Publicación de imágenes a un registro y despliegue automatizado: fuera de
  alcance; el CI de este cambio solo construye.
