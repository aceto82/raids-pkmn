/**
 * PRODUCCIÓN — PLACEHOLDER (change fix-production-environment-placeholder, F1 del
 * informe de revisión 2026-12-16): aún no existe servidor de producción; completar al
 * desplegar:
 * - backendUrl: mantener '' (rutas relativas, same-origin) si el despliegue usa un reverse
 *   proxy (nginx) que proxea /api, /oauth2/** y /logout al backend; si la API vive en otro
 *   origen, fijar su URL absoluta y registrar el origen del frontend en
 *   app.security.allowed-origins del backend.
 * - frontendUrl: origen ABSOLUTO del frontend en producción. Lo usa el interceptor de
 *   login como returnUrl y lo valida ReturnUrlFilter contra app.security.allowed-origins.
 */
export const environment = {
  production: true,
  backendUrl: '',
  frontendUrl: '',
};
