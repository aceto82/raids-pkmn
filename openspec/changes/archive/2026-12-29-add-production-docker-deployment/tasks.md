# Tasks

## 1. Imagen del backend

- [x] 1.1 Crear `backend/Dockerfile` multi-stage (Maven → JRE 21 Alpine, usuario no root, `HEALTHCHECK` sobre `/actuator/health`) y `backend/.dockerignore`; verificar que `docker build -t raids-backend backend/` completa sin errores
- [x] 1.2 Separar las URIs OAuth2 de `application.yml` en públicas (`KEYCLOAK_AUTH_URL`: autorización y logout) e internas (`KEYCLOAK_INTERNAL_URL`, con fallback a `KEYCLOAK_AUTH_URL`); verificar que `mvn test` sigue en verde y que el arranque local con `localhost:8181` no cambia de comportamiento

## 2. Imagen del frontend y nginx

- [x] 2.1 Crear `frontend/nginx.conf` (SPA con `try_files`, proxy de `/api/**`, `/oauth2/**`, `/logout` a backend y `/realms/**` a Keycloak, sin buffering y con timeout largo para `/api/v1/raids/stream`) y verificar que `nginx -t` la acepta en la imagen
- [x] 2.2 Crear `frontend/Dockerfile` multi-stage (pnpm con lockfile congelado, build-arg `FRONTEND_URL` inyectado en `environment.prod.ts`, etapa final `nginx-unprivileged` en 8080) y `frontend/.dockerignore`; verificar que `docker build --build-arg FRONTEND_URL=<origen de ejemplo> -t raids-frontend frontend/` completa y que el `dist/` resultante usa ese `frontendUrl`

## 3. Provisioning de Keycloak para producción

- [x] 3.1 Crear `keycloak/provisioning/provision-keycloak-prod.mjs`: espera a Keycloak, fija vía Admin API el secreto del cliente y las redirect URIs / post-logout URIs desde `APP_PUBLIC_URL`, sin crear usuarios; verificar ejecutándolo dos veces seguidas contra un Keycloak efímero y que la segunda ejecución no cambia la configuración ni falla

## 4. Compose de producción

- [x] 4.1 Crear `docker-compose.prod.yml` como override de `docker-compose.yml`: servicios `backend`, `frontend` y `keycloak-provision`, puertos de Postgres/Keycloak en `[]`, `restart` en Keycloak, variables obligatorias con `${VAR:?...}` y `depends_on` por salud (`service_completed_successfully` para el provisioning); verificar que `docker compose -f docker-compose.yml -f docker-compose.prod.yml config` renderiza sin errores
- [x] 4.2 Añadir las variables nuevas (`APP_PUBLIC_URL`, `APP_HTTP_PORT`) al `.env.example` con valores de ejemplo no secretos y verificar que un arranque con una variable obligatoria ausente falla antes de levantar servicios

## 5. CI de build de imágenes

- [x] 5.1 Crear `.github/workflows/docker-build-ci.yml` (push a `main` + pull_request, cancelación en curso): construye ambas imágenes sin publicar; verificar que el workflow aparece en la lista de workflows y que un build local de ambas imágenes con los mismos comandos pasa

## 6. Verificación de integración y documentación

- [x] 6.1 Levantar el stack completo con `-f docker-compose.yml -f docker-compose.prod.yml up -d --build` sobre volúmenes nuevos y verificar: login OAuth2 completo, llamada a la API autenticada, envío de una raid y recepción de su evento SSE a través de nginx, y que los puertos de Postgres/Keycloak no están publicados en el host
- [x] 6.2 Documentar en `README.md` el despliegue de producción (variables, arranque con el override, rollback) y actualizar el estado de "estrategia de despliegue"; verificar que los comandos documentados son los ejecutados en 6.1
