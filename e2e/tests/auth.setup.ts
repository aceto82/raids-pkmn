import { test as setup, expect } from "@playwright/test";
import type { Page } from "@playwright/test";
import { mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

import { loadEnv } from "../scripts/provision-keycloak.mjs";

const E2E_DIR = dirname(dirname(fileURLToPath(import.meta.url)));
const AUTH_DIR = join(E2E_DIR, ".auth");

const env = loadEnv();

// El realm usa `registrationEmailAsUsername: true` (change
// enable-keycloak-self-registration): el username de toda cuenta es su email.
// El provisioning crea los usuarios de prueba con email = `<username>@e2e.local`,
// así que el login se hace con ese email, no con el nombre corto.
const loginEmail = (username: string): string => `${username}@e2e.local`;

/**
 * Login real por UI: el frontend (sin sesión) redirige al backend
 * (/oauth2/authorization/keycloak?returnUrl=...) y de ahí a Keycloak. Rellenamos
 * el formulario de Keycloak y, tras el callback, el flujo vuelve al frontend
 * (returnUrl) con la cookie de sesión JSESSIONID ya establecida.
 */
async function login(page: Page, username: string, password: string): Promise<void> {
  await page.goto("/");
  // Espera a que atraviese las redirecciones hasta el formulario de Keycloak.
  await page.locator("#username").waitFor({ state: "visible", timeout: 30_000 });
  await page.fill("#username", loginEmail(username));
  await page.fill("#password", password);
  await page.locator("#kc-login").click();
  // El flujo termina de vuelta en el frontend (returnUrl = environment.frontendUrl).
  await page.waitForURL(/localhost:4200/, { timeout: 30_000 });
}

setup("inicia sesión como usuario principal", async ({ page }) => {
  expect(env.E2E_PRIMARY_USERNAME, "Falta E2E_PRIMARY_USERNAME (ver e2e/.env.e2e.example)").toBeTruthy();
  mkdirSync(AUTH_DIR, { recursive: true });
  await login(page, env.E2E_PRIMARY_USERNAME!, env.E2E_PRIMARY_PASSWORD!);
  await page.context().storageState({ path: join(AUTH_DIR, "primary.json") });
});

setup("inicia sesión como usuario administrador", async ({ page }) => {
  expect(env.E2E_ADMIN_USERNAME, "Falta E2E_ADMIN_USERNAME (ver e2e/.env.e2e.example)").toBeTruthy();
  mkdirSync(AUTH_DIR, { recursive: true });
  await login(page, env.E2E_ADMIN_USERNAME!, env.E2E_ADMIN_PASSWORD!);
  await page.context().storageState({ path: join(AUTH_DIR, "admin.json") });
});

setup("inicia sesión como usuario secundario", async ({ page }) => {
  expect(env.E2E_SECONDARY_USERNAME, "Falta E2E_SECONDARY_USERNAME (ver e2e/.env.e2e.example)").toBeTruthy();
  mkdirSync(AUTH_DIR, { recursive: true });
  await login(page, env.E2E_SECONDARY_USERNAME!, env.E2E_SECONDARY_PASSWORD!);
  await page.context().storageState({ path: join(AUTH_DIR, "secondary.json") });
});