import { defineConfig, devices } from "@playwright/test";

const isCI = Boolean(process.env.CI);
const BASE_URL = process.env.E2E_BASE_URL ?? "http://localhost:4200";

// Servidores de aplicación a nivel de PROYECTO (no de config): el webServer de
// config arranca ANTES del globalSetup, y aquí el globalSetup levanta primero la
// infraestructura (docker compose) y aprovisiona las identidades. Al estar a nivel
// de proyecto, corre DESPUÉS del globalSetup (verificado en Playwright 1.66).
//
// reuseExistingServer siempre activo: el proyecto `setup` arranca los servidores y
// el proyecto `chromium` los reutiliza (evita un doble arranque que fallaría en CI).
// También permite reutilizar el stack ya levantado con dev.sh en local.
const backendServer = {
  command: "./mvnw spring-boot:run",
  cwd: "../backend",
  // Actuator se sirve en el puerto de management interno (9000, ver
  // add-backend-observability); en 8080 responde 404 y el wait de Playwright
  // nunca se satisfaría.
  url: "http://localhost:9000/actuator/health",
  reuseExistingServer: true,
  timeout: 180_000,
  // Catálogo determinista: sin refresco de PokeAPI al arrancar (ver design D6).
  env: { POKEMON_API_REFRESH_ON_STARTUP: "false" },
};

const frontendServer = {
  command: "pnpm start",
  cwd: "../frontend",
  url: "http://localhost:4200",
  reuseExistingServer: true,
  timeout: 180_000,
};

export default defineConfig({
  testDir: "./tests",
  // Un solo worker: los tests comparten usuarios autenticados (límite de 20 raids
  // activas, eventos SSE que llegan a todas las conexiones del usuario). Ver D5.
  workers: 1,
  fullyParallel: false,
  retries: isCI ? 2 : 0,
  reporter: [
    ["list"],
    ["html", { outputFolder: "playwright-report", open: "never" }],
  ],
  use: {
    baseURL: BASE_URL,
    trace: "on-first-retry",
    video: "retain-on-failure",
    screenshot: "retain-on-failure",
    // El flujo de "copiar texto" necesita leer/escribir el portapapeles.
    permissions: ["clipboard-read", "clipboard-write"],
  },
  globalSetup: "./global-setup.ts",
  projects: [
    {
      // Login real por UI para cada usuario de prueba → storageState en e2e/.auth/.
      name: "setup",
      testMatch: /auth\.setup\.ts/,
      webServer: [backendServer, frontendServer],
    },
    {
      name: "chromium",
      testIgnore: /auth\.setup\.ts/,
      use: { ...devices["Desktop Chrome"], storageState: ".auth/primary.json" },
      dependencies: ["setup"],
      webServer: [backendServer, frontendServer],
    },
  ],
});