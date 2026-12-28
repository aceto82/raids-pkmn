// Provisioning de identidades E2E sobre la Admin REST de Keycloak.
//
// Crea (o actualiza) los dos usuarios de prueba, fija el secret del cliente del
// backend y el loginTheme del realm, todo a partir de variables de entorno. Los
// secretos NUNCA se versionan:
// se leen de process.env o de e2e/.env.e2e (gitignoreado, ver .env.e2e.example).
//
// Uso:
//   node e2e/scripts/provision-keycloak.mjs
//
// El script también exporta provisionKeycloak() para que el globalSetup de
// Playwright lo ejecute como parte del arranque de la suite.
//
// Requisitos previos: Keycloak arrancado con el realm exportado
// (docker-compose.yml monta e2e/keycloak y usa --import-realm).

import { readFileSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const SCRIPT_DIR = dirname(fileURLToPath(import.meta.url));
const E2E_DIR = join(SCRIPT_DIR, "..");
const REPO_ROOT = join(E2E_DIR, "..");

// Valores por defecto compartidos con el resto del stack (compose/yml/README).
const DEFAULTS = {
  KEYCLOAK_AUTH_URL: "http://localhost:8181",
  KEYCLOAK_REALM: "raid-pkm-realm",
  KEYCLOAK_ADMIN: "admin",
  KEYCLOAK_CLIENT_ID: "raids-pkmn-backend",
};

// Login theme personalizado (keycloak-themes/raids-pkmn): oculta el título del
// realm en la página de login. El export del realm ya lo declara para el primer
// arranque; este script lo fija también sobre datos existentes (ver paso 1b).
const LOGIN_THEME = "raids-pkmn";

// Variables obligatorias: sin ellas el provisioning no puede ejecutarse.
const REQUIRED = [
  "KEYCLOAK_ADMIN_PASSWORD",
  "KEYCLOAK_CLIENT_SECRET",
  "E2E_PRIMARY_USERNAME",
  "E2E_PRIMARY_PASSWORD",
  "E2E_SECONDARY_USERNAME",
  "E2E_SECONDARY_PASSWORD",
];

/**
 * Combina las fuentes de configuración por prioridad:
 *   process.env  (CI inyecta secretos por env; tiene máxima prioridad)
 *   .env raíz    (mismas variables infra que carga el backend vía
 *                 spring.config.import → el secret del cliente coincide con el
 *                 del backend y no hay que duplicarlo)
 *   e2e/.env.e2e (credenciales específicas de E2E, sobre todo los usuarios)
 * Lo que ya está en una fuente de mayor prioridad no se pisa.
 */
export function loadEnv() {
  const env = { ...process.env };
  // .env raíz antes que e2e/.env.e2e: las variables de infraestructura
  // (KEYCLOAK_*) deben coincidir con las que usa el backend.
  for (const file of [join(REPO_ROOT, ".env"), join(E2E_DIR, ".env.e2e")]) {
    if (!existsSync(file)) continue;
    for (const line of readFileSync(file, "utf8").split("\n")) {
      const trimmed = line.trim();
      if (!trimmed || trimmed.startsWith("#")) continue;
      const eq = trimmed.indexOf("=");
      if (eq <= 0) continue;
      const key = trimmed.slice(0, eq).trim();
      const value = trimmed.slice(eq + 1).trim();
      if (value && !(key in env)) env[key] = value;
    }
  }
  return env;
}

function resolveConfig(env) {
  const missing = REQUIRED.filter((key) => !env[key]);
  if (missing.length > 0) {
    throw new Error(
      `Faltan variables de entorno requeridas: ${missing.join(", ")}.\n` +
        `Copia e2e/.env.e2e.example a e2e/.env.e2e y complétalas, o expórtalas en el entorno.`,
    );
  }
  return {
    baseUrl: (env.KEYCLOAK_AUTH_URL || DEFAULTS.KEYCLOAK_AUTH_URL).replace(/\/+$/, ""),
    realm: env.KEYCLOAK_REALM || DEFAULTS.KEYCLOAK_REALM,
    adminUsername: env.KEYCLOAK_ADMIN || DEFAULTS.KEYCLOAK_ADMIN,
    adminPassword: env.KEYCLOAK_ADMIN_PASSWORD,
    clientId: env.KEYCLOAK_CLIENT_ID || DEFAULTS.KEYCLOAK_CLIENT_ID,
    clientSecret: env.KEYCLOAK_CLIENT_SECRET,
    users: [
      { username: env.E2E_PRIMARY_USERNAME, password: env.E2E_PRIMARY_PASSWORD },
      { username: env.E2E_SECONDARY_USERNAME, password: env.E2E_SECONDARY_PASSWORD },
    ],
    // Usuario administrador E2E (opcional): solo si se definen sus variables.
    adminUser: env.E2E_ADMIN_USERNAME && env.E2E_ADMIN_PASSWORD
      ? { username: env.E2E_ADMIN_USERNAME, password: env.E2E_ADMIN_PASSWORD }
      : null,
  };
}

async function request(baseUrl, path, { method = "GET", token, body } = {}) {
  const response = await fetch(`${baseUrl}${path}`, {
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

async function getAdminToken(config) {
  const form = new URLSearchParams({
    client_id: "admin-cli",
    username: config.adminUsername,
    password: config.adminPassword,
    grant_type: "password",
  });
  const response = await fetch(
    `${config.baseUrl}/realms/master/protocol/openid-connect/token`,
    { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" }, body: form },
  );
  if (!response.ok) {
    throw new Error(
      `No se pudo obtener el token de admin de Keycloak (${response.status}). ` +
        `Verifica KEYCLOAK_ADMIN y KEYCLOAK_ADMIN_PASSWORD.`,
    );
  }
  const data = await response.json();
  return data.access_token;
}

async function provisionKeycloak(env = loadEnv()) {
  const config = resolveConfig(env);
  const token = await getAdminToken(config);
  const admin = (path, options) => request(config.baseUrl, path, { ...options, token });

  // 1. El realm debe existir (lo crea el import de e2e/keycloak al arrancar).
  try {
    await admin(`/admin/realms/${encodeURIComponent(config.realm)}`);
  } catch {
    throw new Error(
      `El realm '${config.realm}' no existe en Keycloak (${config.baseUrl}). ` +
        `Arranca el stack con docker compose up -d (el servicio keycloak importa el realm de e2e/keycloak).`,
    );
  }

  // 1b. Fijar loginTheme y la configuración de auto-registro del realm.
  // El --import-realm no reaplica cambios sobre datos existentes, así que este
  // paso cubre bases ya creadas. Se lee la representación actual y se reenvía
  // completa, cambiando solo los campos que difieren (idempotente).
  const realmRep = await admin(`/admin/realms/${encodeURIComponent(config.realm)}`).then((r) =>
    r.json(),
  );
  const realmFix = { loginTheme: LOGIN_THEME, registrationAllowed: true, registrationEmailAsUsername: true, verifyEmail: false };
  const realmDrift = Object.entries(realmFix).filter(([key, value]) => realmRep[key] !== value);
  if (realmDrift.length > 0) {
    await admin(`/admin/realms/${encodeURIComponent(config.realm)}`, {
      method: "PUT",
      body: { ...realmRep, ...realmFix },
    });
    console.log(`✓ Realm actualizado (${realmDrift.map(([key]) => key).join(", ")}).`);
  }

  // 2. Roles de realm ROLE_USER/ROLE_ADMIN (idempotente; el export ya los declara,
  // esto cubre bases ya creadas). La asignación de ROLE_ADMIN es explícita, nunca
  // por defecto; ROLE_USER es el rol por defecto vía defaultRoles del export.
  for (const roleName of ["ROLE_USER", "ROLE_ADMIN"]) {
    await ensureRealmRole(admin, config.realm, roleName);
  }

  // 2b. Limpieza de los roles legacy 'admin'/'user' (bases creadas antes del
  // renombrado): reasignar sus usuarios a los nombres nuevos antes de borrarlos.
  // El orden importa: un rol referenciado no se puede eliminar (Keycloak lo
  // oculta del listado pero mantiene la referencia).
  for (const [legacy, replacement] of [
    ["admin", "ROLE_ADMIN"],
    ["user", "ROLE_USER"],
  ]) {
    const legacyRole = await admin(`/admin/realms/${encodeURIComponent(config.realm)}/roles/${encodeURIComponent(legacy)}`)
      .then((r) => r.json())
      .catch(() => null);
    if (!legacyRole) continue;
    const holders = await admin(
      `/admin/realms/${encodeURIComponent(config.realm)}/users-in-role?roleName=${encodeURIComponent(legacy)}&briefRepresentation=true`,
    ).then((r) => r.json());
    for (const holder of holders) {
      await assignRealmRole(admin, config.realm, holder.id, replacement);
    }
    await admin(`/admin/realms/${encodeURIComponent(config.realm)}/roles/${encodeURIComponent(legacy)}`, {
      method: "DELETE",
    });
    console.log(`✓ Rol legacy '${legacy}' eliminado (${holders.length} usuario(s) reasignado(s) a '${replacement}').`);
  }

  // 3. Fijar el secret del cliente del backend (el export no lo contiene).
  const clients = await admin(
    `/admin/realms/${encodeURIComponent(config.realm)}/clients?clientId=${encodeURIComponent(config.clientId)}`,
  ).then((r) => r.json());
  const client = clients.find((c) => c.clientId === config.clientId);
  if (!client) {
    throw new Error(
      `El cliente '${config.clientId}' no existe en el realm '${config.realm}'. ` +
        `¿Arrancó Keycloak con el realm exportado (e2e/keycloak/raid-pkm-realm-realm.json)?`,
    );
  }
  await admin(`/admin/realms/${encodeURIComponent(config.realm)}/clients/${client.id}`, {
    method: "PUT",
    body: { ...client, secret: config.clientSecret },
  });
  console.log(`✓ Secret del cliente '${config.clientId}' fijado.`);

  // 4. Crear o actualizar los usuarios de prueba (idempotente).
  const provisioned = [];
  for (const user of config.users) {
    const found = await admin(
      `/admin/realms/${encodeURIComponent(config.realm)}/users?username=${encodeURIComponent(user.username)}`,
    ).then((r) => r.json());
    const profile = deriveProfile(user.username);
    // La búsqueda por username es parcial (contiene), así que se filtra por
    // igualdad exacta de username o email; sin esto, una cuenta registrada
    // antes (email como username) puede no aparecer y reintentar su creación
    // da 409 'User exists with same email'.
    const existing = found.find(
      (u) => u.username === user.username || u.email === profile.email,
    );
    let userId;
    if (existing) {
      userId = existing.id;
      // Completar el perfil si quedó incompleto en una ejecución anterior.
      if (!existing.email || !existing.firstName || !existing.lastName) {
        await admin(`/admin/realms/${encodeURIComponent(config.realm)}/users/${userId}`, {
          method: "PUT",
          body: { ...existing, ...profile },
        });
      }
    } else {
      userId = await createUser(admin, config.realm, {
        username: user.username,
        enabled: true,
        ...profile,
      });
    }
    await admin(`/admin/realms/${encodeURIComponent(config.realm)}/users/${userId}/reset-password`, {
      method: "PUT",
      body: { type: "password", value: user.password, temporary: false },
    });
    console.log(`✓ Usuario '${user.username}' ${existing ? "actualizado" : "creado"} con contraseña.`);
    provisioned.push({ username: user.username, userId, isAdmin: false });
  }
  if (config.adminUser) {
    const userId = await upsertUser(admin, config, config.adminUser);
    provisioned.push({ username: config.adminUser.username, userId, isAdmin: true });
  }
  // Asignar roles: ROLE_ADMIN solo al usuario administrador dedicado; el resto
  // recibe ROLE_USER (ya lo trae por defaultRole, se reafirma por si acaso).
  for (const entry of provisioned) {
    await assignRealmRole(admin, config.realm, entry.userId, entry.isAdmin ? "ROLE_ADMIN" : "ROLE_USER");
  }

  console.log("Provisioning E2E completado.");
}

/** Crea el rol de realm si no existe (409 = ya existe, se ignora). */
async function ensureRealmRole(admin, realm, roleName) {
  const existing = await admin(`/admin/realms/${encodeURIComponent(realm)}/roles/${encodeURIComponent(roleName)}`)
    .then((r) => r.json())
    .catch(() => null);
  if (!existing) {
    await admin(`/admin/realms/${encodeURIComponent(realm)}/roles`, {
      method: "POST",
      body: { name: roleName },
    }).catch(() => {});
  }
}

/** Asigna un rol de realm a un usuario (idempotente: reasignar es no-op en Keycloak). */
async function assignRealmRole(admin, realm, userId, roleName) {
  const role = await admin(`/admin/realms/${encodeURIComponent(realm)}/roles/${encodeURIComponent(roleName)}`)
    .then((r) => r.json());
  await admin(`/admin/realms/${encodeURIComponent(realm)}/users/${userId}/role-mappings/realm`, {
    method: "POST",
    body: [{ id: role.id, name: role.name }],
  });
}

/** Crea o actualiza un usuario de prueba (misma lógica que el bucle principal). */
async function upsertUser(admin, config, user) {
  const found = await admin(
    `/admin/realms/${encodeURIComponent(config.realm)}/users?username=${encodeURIComponent(user.username)}`,
  ).then((r) => r.json());
  const profile = deriveProfile(user.username);
  // Mismo criterio que el bucle principal: igualdad exacta por username o email.
  const existing = found.find(
    (u) => u.username === user.username || u.email === profile.email,
  );
  let userId;
  if (existing) {
    userId = existing.id;
  } else {
    userId = await createUser(admin, config.realm, {
      username: user.username,
      enabled: true,
      ...deriveProfile(user.username),
    });
  }
  await admin(`/admin/realms/${encodeURIComponent(config.realm)}/users/${userId}/reset-password`, {
    method: "PUT",
    body: { type: "password", value: user.password, temporary: false },
  });
  console.log(`✓ Usuario '${user.username}' ${existing ? "actualizado" : "creado"} con contraseña.`);
  return userId;
}

/**
 * Perfil completo para los usuarios de prueba. Keycloak 26 considera "not fully
 * set up" a las cuentas sin email/nombre/apellido y rechaza la autenticación
 * (direct grant y resto de flujos), así que el provisioning los crea completos.
 * Los valores son deterministas a partir del username.
 */
function deriveProfile(username) {
  return {
    email: `${username}@e2e.local`,
    firstName: "E2E",
    lastName: username,
  };
}

async function createUser(admin, realm, body) {
  const response = await admin(`/admin/realms/${encodeURIComponent(realm)}/users`, {
    method: "POST",
    body,
  });
  const location = response.headers.get("Location") ?? "";
  const id = location.split("/").pop();
  if (!id) throw new Error(`No se pudo obtener el id del usuario creado '${body.username}'.`);
  return id;
}

// Entrada CLI: solo si se ejecuta directamente (no al ser importado por globalSetup).
if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) {
  provisionKeycloak()
    .catch((error) => {
      console.error(`Error de provisioning: ${error.message}`);
      process.exitCode = 1;
    });
}