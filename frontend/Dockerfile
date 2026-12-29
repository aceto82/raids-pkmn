# syntax=docker/dockerfile:1

# Imagen de producción del frontend (change add-production-docker-deployment).
# Multi-stage: build de Angular con pnpm (lockfile congelado) y servicio del
# dist/ estático con nginx unprivileged en el puerto 8080. El mismo nginx hace
# de reverse proxy same-origin (ver nginx.conf).

# ---- Etapa de build: bundle de producción ----
FROM node:24-alpine AS build
WORKDIR /build
# La versión de pnpm sale del campo "packageManager" de package.json.
RUN corepack enable
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .

# Origen público del despliegue: obligatorio y se inyecta en environment.prod.ts
# antes del build. backendUrl queda relativo (''): el mismo nginx proxea /api,
# /oauth2 y /realms, así que la SPA habla same-origin (ver nginx.conf).
ARG FRONTEND_URL
RUN test -n "$FRONTEND_URL" || { echo "ERROR: el build-arg FRONTEND_URL es obligatorio (origen público del despliegue)"; exit 1; }
RUN sed -i "s|frontendUrl: ''|frontendUrl: '${FRONTEND_URL}'|" src/environments/environment.prod.ts
RUN pnpm build

# ---- Etapa de runtime: nginx sirviendo el dist (no root) ----
FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/raids-pkmn-frontend/browser /usr/share/nginx/html
EXPOSE 8080
