// Provisioning de producción de Keycloak (change add-production-docker-deployment).
//
// Se ejecuta como job one-shot del stack de producción (docker-compose.prod.yml)
// DESPUÉS de que Keycloak arrancó con `--import-realm`: fija, de forma
// idempotente, la configuración del cliente del backend que el export
// versionado no puede contener:
//   - el secreto del cliente (nunca se versiona);
//   - las redirect URIs y la post-logout URI al origen público del despliegue
//     (APP_PUBLIC_URL), en lugar de las de localhost del export de desarrollo.
//
// NO crea usuarios ni roles: el export ya trae realm, roles, auto-registro y
// login theme. El provisioning de identidades de prueba vive en
// e2e/scripts/provision-keycloak.mjs y es ajeno a producción.
//
// Uso (el compose inyecta las variables; para ejecución manual):
//   KEYCLOAK_URL=http://localhost:8181 KEYCLOAK_REALM=raid-pkm-realm \
//   KEYCLOAK_CLIENT_ID=raids-pkmn-backend KEYCLOAK_CLIENT_SECRET=... \
//   KEYCLOAK_ADMIN_PASSWORD=... APP_PUBLIC_URL=http://localhost:8090 \
//   node keycloak/provisioning/provision-keycloak-prod.mjs
//
// Variables obligatorias: KEYCLOAK_URL, KEYCLOAK_REALM, KEYCLOAK_CLIENT_ID,
// KEYCLOAK_CLIENT_SECRET, KEYCLOAK_ADMIN_PASSWORD, APP_PUBLIC_URL.
// Opcionales: KEYCLOAK_ADMIN (default "admin"), WAIT_TIMEOUT_SECONDS (default 120).

const REQUIRED = [
  "KEYCLOAK_URL",
  "KEYCLOAK_REALM",
  "KEYCLOAK_CLIENT_ID",
  "KEYCLOAK_CLIENT_SECRET",
  "KEYCLOAK_ADMIN_PASSWORD",
  "APP_PUBLIC_URL",
];

const config = {
  baseUrl: (process.env.KEYCLOAK_URL || "").replace(/\/+$/, ""),
  realm: process.env.KEYCLOAK_REALM,
  clientId: process.env.KEYCLOAK_CLIENT_ID,
  clientSecret: process.env.KEYCLOAK_CLIENT_SECRET,
  adminUsername: process.env.KEYCLOAK_ADMIN || "admin",
  adminPassword: process.env.KEYCLOAK_ADMIN_PASSWORD,
  publicUrl: (process.env.APP_PUBLIC_URL || "").replace(/\/+$/, ""),
  waitTimeoutSeconds: Number(process.env.WAIT_TIMEOUT_SECONDS || 120),
};

const missing = REQUIRED.filter((key) => !process.env[key]);
if (missing.length > 0) {
  console.error(
    `Faltan variables de entorno requeridas: ${missing.join(", ")}. ` +
      `En el stack de producción las define docker-compose.prod.yml.`,
  );
  process.exit(1);
}

async function request(path, { method = "GET", token, body } = {}) {
  const response = await fetch(`${config.baseUrl}${path}`, {
    method,
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(body ? { "Content-Type": "application/json" } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (!response.ok) {
    const detail = (await response.text()).slice(0, 300);
    throw new Error(`${method} ${path} → ${response.status}: ${detail}`);
  }
  return response;
}

/** Espera a que el realm importado exista (Keycloak termina de arrancar). */
async function waitForRealm() {
  const deadline = Date.now() + config.waitTimeoutSeconds * 1000;
  for (;;) {
    try {
      const response = await fetch(`${config.baseUrl}/realms/${encodeURIComponent(config.realm)}`);
      if (response.ok) return;
    } catch {
      // Keycloak aún no acepta conexiones: se reintenta.
    }
    if (Date.now() > deadline) {
      throw new Error(
        `Keycloak no respondió por el realm '${config.realm}' en ${config.waitTimeoutSeconds}s (${config.baseUrl}).`,
      );
    }
    await new Promise((resolve) => setTimeout(resolve, 3000));
  }
}

async function getAdminToken() {
  const form = new URLSearchParams({
    client_id: "admin-cli",
    username: config.adminUsername,
    password: config.adminPassword,
    grant_type: "password",
  });
  const response = await fetch(
    `${config.baseUrl}/realms/master/protocol/openid-connect/token`,
    {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: form,
    },
  );
  if (!response.ok) {
    throw new Error(
      `No se pudo obtener el token de admin de Keycloak (${response.status}). ` +
        `Verifica KEYCLOAK_ADMIN y KEYCLOAK_ADMIN_PASSWORD.`,
    );
  }
  return (await response.json()).access_token;
}

async function main() {
  await waitForRealm();
  console.log(`✓ Keycloak disponible (${config.baseUrl}, realm '${config.realm}').`);

  const token = await getAdminToken();
  const admin = (path, options) => request(path, { ...options, token });

  const clients = await admin(
    `/admin/realms/${encodeURIComponent(config.realm)}/clients?clientId=${encodeURIComponent(config.clientId)}`,
  ).then((r) => r.json());
  const client = clients.find((c) => c.clientId === config.clientId);
  if (!client) {
    throw new Error(
      `El cliente '${config.clientId}' no existe en el realm '${config.realm}'. ` +
        `Verifica que Keycloak arrancó con --import-realm y que KEYCLOAK_CLIENT_ID es correcto.`,
    );
  }

  // PUT idempotente: repetir la ejecución vuelve a fijar los mismos valores.
  const updated = {
    ...client,
    secret: config.clientSecret,
    redirectUris: [`${config.publicUrl}/oauth2/callback`],
    attributes: {
      ...client.attributes,
      "post.logout.redirect.uris": config.publicUrl,
    },
  };
  await admin(`/admin/realms/${encodeURIComponent(config.realm)}/clients/${client.id}`, {
    method: "PUT",
    body: updated,
  });

  // Relectura de verificación: la configuración quedó como se esperaba.
  const stored = await admin(`/admin/realms/${encodeURIComponent(config.realm)}/clients/${client.id}`).then(
    (r) => r.json(),
  );
  const expectedRedirect = `${config.publicUrl}/oauth2/callback`;
  const expectedLogout = config.publicUrl;
  if (!Array.isArray(stored.redirectUris) || !stored.redirectUris.includes(expectedRedirect)) {
    throw new Error(`redirectUris no quedó como se esperaba: ${JSON.stringify(stored.redirectUris)}`);
  }
  if (stored.attributes?.["post.logout.redirect.uris"] !== expectedLogout) {
    throw new Error(
      `post.logout.redirect.uris no quedó como se esperaba: ${stored.attributes?.["post.logout.redirect.uris"]}`,
    );
  }

  // Resumen sin secretos: el valor del secreto nunca se imprime.
  console.log(
    `✓ Cliente '${config.clientId}' provisionado: secret fijado, ` +
      `redirectUris=${JSON.stringify(stored.redirectUris)}, ` +
      `post.logout.redirect.uris=${stored.attributes["post.logout.redirect.uris"]}.`,
  );
}

main().catch((error) => {
  console.error(`Provisioning de producción fallido: ${error.message}`);
  process.exit(1);
});
