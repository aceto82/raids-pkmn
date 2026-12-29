/**
 * Entorno de producción (change add-production-docker-deployment).
 *
 * - backendUrl: se mantiene '' (rutas relativas, same-origin) por diseño: el
 *   nginx de producción proxea /api, /oauth2/** y /logout al backend, así que
 *   la SPA no necesita una URL absoluta de la API.
 * - frontendUrl: origen ABSOLUTO del frontend. El build de la imagen
 *   (frontend/Dockerfile) lo inyecta mediante el build-arg FRONTEND_URL con
 *   sed antes de compilar; los valores de este archivo son el fallback para
 *   builds locales y de CI. Lo usa el interceptor de login como returnUrl y lo
 *   valida ReturnUrlFilter contra app.security.allowed-origins.
 */
export const environment = {
  production: true,
  backendUrl: '',
  frontendUrl: '',
};
