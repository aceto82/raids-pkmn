import { spawnSync } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const E2E_DIR = dirname(fileURLToPath(import.meta.url));
const REPO_ROOT = join(E2E_DIR, "..");

const KEYCLOAK_URL = (process.env.KEYCLOAK_AUTH_URL ?? "http://localhost:8181").replace(/\/+$/, "");
const KEYCLOAK_REALM = process.env.KEYCLOAK_REALM ?? "raid-pkm-realm";

/** Espera a que el realm importado (e2e/keycloak) responda. */
async function waitForRealm(timeoutMs = 120_000): Promise<void> {
  const url = `${KEYCLOAK_URL}/realms/${KEYCLOAK_REALM}`;
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    try {
      const response = await fetch(url);
      if (response.ok) return;
    } catch {
      // Keycloak aún arrancando.
    }
    await new Promise((resolve) => setTimeout(resolve, 2000));
  }
  throw new Error(`El realm '${KEYCLOAK_REALM}' no respondió en ${url} tras ${timeoutMs / 1000}s.`);
}

export default async function globalSetup(): Promise<void> {
  // 1. Infraestructura (Keycloak + bases de datos). Idempotente: si el stack de
  //    desarrollo ya está levantado (dev.sh), no cambia nada. --wait bloquea hasta
  //    que todos los health checks pasen.
  const compose = spawnSync("docker", ["compose", "up", "-d", "--wait"], {
    cwd: REPO_ROOT,
    stdio: "inherit",
  });
  if (compose.status !== 0) {
    throw new Error(
      "`docker compose up -d --wait` falló (¿Docker está corriendo?). Revisa la salida de arriba.",
    );
  }

  // 2. Esperar a que el realm importado al arrancar esté disponible.
  await waitForRealm();

  // 3. Provisionar las identidades E2E (usuarios de prueba + client secret) desde
  //    variables de entorno. El script combina process.env + .env raíz + e2e/.env.e2e
  //    (ver e2e/.env.e2e.example). Es idempotente.
  const provision = spawnSync(process.execPath, ["scripts/provision-keycloak.mjs"], {
    cwd: E2E_DIR,
    stdio: "inherit",
  });
  if (provision.status !== 0) {
    throw new Error("El provisioning de identidades E2E falló (ver el error de arriba).");
  }
}