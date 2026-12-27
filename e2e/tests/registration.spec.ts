import { test, expect } from "@playwright/test";

import {
  BACKEND_URL,
  newRegistrationIdentity,
  openLoginPage,
  registerLink,
  submitRegistration,
} from "../helpers/registration";

/**
 * 6.1/6.2 — Auto-registro (change enable-keycloak-self-registration): el realm
 * permite el registro desde la página de login (registrationAllowed), con el
 * email como identificador y sin verificación de email. El alta completa el
 * mismo flujo de autorización del backend y deja la sesión establecida.
 *
 * Credenciales generadas en tiempo de ejecución (ninguna se versiona). Cada
 * registro crea una cuenta real en el realm: los emails llevan un sufijo aleatorio.
 */
test.describe("auto-registro", () => {
  test("un usuario nuevo se registra y queda autenticado en la aplicación", async ({
    browser,
  }) => {
    const identity = newRegistrationIdentity();
    // Contexto limpio propio: la cuenta se registra y se verifica en ÉL (la
    // cookie de sesión viaja con el contexto, no con el fixture `page`).
    const { context, page } = await openLoginPage(browser);

    await expect(registerLink(page)).toBeVisible();
    await registerLink(page).click();
    await expect(page.locator("#email")).toBeVisible({ timeout: 15_000 });

    await submitRegistration(page, identity);

    // El registro completa el flujo OIDC: el backend redirige al frontend con
    // la cookie de sesión establecida (igual que el login por UI).
    await expect(page).toHaveURL(/localhost:4200/, { timeout: 30_000 });

    // La aplicación reconoce la sesión: GET /api/v1/me responde 200 con el
    // email como identificador (registrationEmailAsUsername).
    const me = await page.request.get(`${BACKEND_URL}/api/v1/me`);
    expect(me.status()).toBe(200);
    const body = await me.json();
    expect(body.username).toBe(identity.email);
    // ROLE_USER por defecto, sin ROLE_ADMIN (verificado en /me: sin prefijo ROLE_).
    expect(body.roles).toContain("USER");
    expect(body.roles).not.toContain("ADMIN");

    await context.close();
  });

  test("el registro con un email ya registrado es rechazado", async ({ browser }) => {
    const identity = newRegistrationIdentity();
    const { context: first, page: firstPage } = await openLoginPage(browser);

    // Primer registro: crea la cuenta.
    await registerLink(firstPage).click();
    await expect(firstPage.locator("#email")).toBeVisible({ timeout: 15_000 });
    await submitRegistration(firstPage, identity);
    await expect(firstPage).toHaveURL(/localhost:4200/, { timeout: 30_000 });
    await first.close();

    // Segundo intento con el mismo email: el registro es rechazado y no hay sesión.
    const { context: second, page: secondPage } = await openLoginPage(browser);
    await registerLink(secondPage).click();
    await expect(secondPage.locator("#email")).toBeVisible({ timeout: 15_000 });
    await submitRegistration(secondPage, identity);

    // Keycloak rechaza el registro: el campo Email queda inválido con el motivo
    // (validación de username/email duplicado) y la página sigue en el flujo de
    // registro de Keycloak — nunca llega al frontend autenticado.
    await expect(secondPage.locator("#email")).toBeVisible({ timeout: 15_000 });
    await expect(secondPage.locator("#email")).toHaveAttribute("aria-invalid", "true");
    await expect(
      secondPage.getByText(/already associated with an existing account/i),
    ).toBeVisible({ timeout: 15_000 });
    expect(secondPage.url()).toContain("8181");
    await second.close();
  });
});
