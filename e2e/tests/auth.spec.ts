import { test, expect } from "@playwright/test";

const BASE_URL = process.env.E2E_BASE_URL ?? "http://localhost:4200";

/**
 * 3.1 — Acceso sin sesión. Toda la API exige autenticación
 * (KeycloakSecurityConfig: anyRequest().authenticated()); sólo /actuator/health es
 * público. Al entrar sin cookie de sesión, la primera llamada recibe 401 y el
 * authInterceptor redirige (vía backend) al login de Keycloak.
 *
 * Usa un contexto explícitamente limpio: `browser.newContext()` hereda el
 * `storageState` del proyecto (autenticado), así que se fuerza un estado vacío
 * para garantizar que no hay sesión.
 */
test("sin sesión, entrar a la app lleva al login de Keycloak", async ({ browser }) => {
  const context = await browser.newContext({
    baseURL: BASE_URL,
    storageState: { cookies: [], origins: [] },
  });
  const page = await context.newPage();

  await page.goto("/");
  await expect(page.locator("#username")).toBeVisible({ timeout: 30_000 });

  await context.close();
});