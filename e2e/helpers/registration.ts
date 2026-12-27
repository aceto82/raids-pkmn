import { expect } from "@playwright/test";
import type { Browser, Page } from "@playwright/test";

const BASE_URL = process.env.E2E_BASE_URL ?? "http://localhost:4200";

/**
 * URL de login de Keycloak dentro del flujo de autorización del backend:
 * el frontend (sin sesión) redirige al backend y de ahí a Keycloak. Se usa
 * un contexto vacío para forzar el flujo completo.
 */
export async function openLoginPage(browser: Browser) {
  const context = await browser.newContext({
    baseURL: BASE_URL,
    storageState: { cookies: [], origins: [] },
  });
  const page = await context.newPage();
  await page.goto("/");
  // Espera a que atraviese las redirecciones hasta el formulario de Keycloak.
  await expect(page.locator("#username")).toBeVisible({ timeout: 30_000 });
  return { context, page };
}

/** URL del backend (callback OIDC y API de sesión). */
export const BACKEND_URL = process.env.E2E_BACKEND_URL ?? "http://localhost:8080";

/** Credenciales desechables generadas en tiempo de ejecución (no versionadas). */
export function newRegistrationIdentity() {
  const random = Math.random().toString(36).slice(2, 10);
  return {
    email: `e2e-${random}@test.local`,
    password: `E2e-${random}!`,
    firstName: "E2E",
    lastName: "Registro",
  };
}

/**
 * Enlace de registro de la página de login de Keycloak. El texto "New user?
 * Register" envuelve un <div> y un <a>; hay que apuntar al <a> (con href),
 * no al contenedor, o el click no navega.
 */
export function registerLink(page: Page) {
  return page.locator("a[href*='login-actions/registration']").first();
}

/** Completa el formulario de registro de Keycloak y lo envía. */
export async function submitRegistration(page: Page, identity: {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
}): Promise<void> {
  await page.locator("#email").fill(identity.email);
  await page.locator("#password").fill(identity.password);
  await page.locator("#password-confirm").fill(identity.password);
  await page.locator("#firstName").fill(identity.firstName);
  await page.locator("#lastName").fill(identity.lastName);
  await page.locator("input.pf-c-button.pf-m-primary[type=submit]").click();
}
