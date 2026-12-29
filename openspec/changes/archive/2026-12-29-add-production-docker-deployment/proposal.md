# Proposal

## Why

Hoy la aplicación solo se puede ejecutar en local (`./mvnw spring-boot:run` +
`ng serve` sobre el compose de desarrollo): no hay Dockerfiles para el backend
ni el frontend, ni un compose de producción, ni validación de los artefactos
de despliegue en CI, y `frontend/src/environments/environment.prod.ts` sigue
siendo un placeholder con orígenes vacíos. Sin esto no existe una forma
reproducible de desplegar la app fuera de la máquina de desarrollo.

## What Changes

- **Dockerfile del backend**: build multi-stage con Maven y ejecución del fat
  jar en una imagen JRE 21, con usuario no root y healthcheck sobre el
  endpoint de Actuator.
- **Dockerfile del frontend**: build con pnpm (lockfile congelado) y servicio
  del `dist/` estático con nginx, que actúa como reverse proxy same-origin:
  proxea `/api/**`, `/oauth2/**` y `/realms/**` a backend y Keycloak, y sirve
  la SPA en el resto de rutas. El origen público del frontend se inyecta en
  build mediante build-arg, completando `environment.prod.ts` (`backendUrl`
  relativo, `frontendUrl` absoluto).
- **`docker-compose.prod.yml` como override de la base**: sobre
  `docker-compose.yml` (Keycloak + PostgreSQL, sin tocar su definición) añade
  los servicios `backend`, `frontend` (nginx) y un job one-shot de
  provisioning de Keycloak, y ajusta puertos y entorno de producción
  (variables obligatorias sin defaults, `restart` en todos los servicios,
  puertos internos no publicados salvo el de nginx).
- **Provisioning idempotente de Keycloak para producción**: tras el import del
  realm versionado, un job one-shot fija el secreto del cliente y las redirect
  URIs / post-logout URIs desde variables de entorno (origen público), sin
  crear usuarios de prueba y sin pasos manuales en consola.
- **CI de build de imágenes**: workflow que construye ambas imágenes Docker en
  cada push a `main` y en cada pull request, validando los Dockerfiles sin
  publicarlas a ningún registro.
- **Documentación**: actualizar `README.md` con la ejecución del stack de
  producción y el `.env.example` con las variables nuevas.

## Capabilities

### New Capabilities

- `production-deployment`: despliegue de la aplicación completa en
  contenedores same-origin tras nginx (backend, frontend y Keycloak con
  provisioning idempotente), con validación de las imágenes en CI.

### Modified Capabilities

<!-- Ninguna: las specs existentes (`keycloak-docker-compose`,
     `local-development`, `frontend-ci`) describen el despliegue de desarrollo
     y los gates de calidad, que no cambian de comportamiento. -->

## Impact

- Archivos nuevos: `backend/Dockerfile`, `backend/.dockerignore`,
  `frontend/Dockerfile`, `frontend/.dockerignore`, `docker-compose.prod.yml`,
  configuración de nginx del frontend, script de provisioning de producción y
  `.github/workflows/docker-build-ci.yml`.
- Archivos modificados: `frontend/src/environments/environment.prod.ts`
  (origen público inyectado en build), `.env.example` y `README.md`.
- Sin cambios de comportamiento de la API, el dominio ni las pantallas: la
  sesión por cookie, CORS y el modelo CSRF se mantienen, precisamente porque
  el despliegue es same-origin.
- No se publica ninguna imagen a un registro en este cambio; la publicación
  queda fuera de alcance.
