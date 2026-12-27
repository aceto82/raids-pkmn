# Design

## Context

La autenticación es server-side: el backend redirige a Keycloak por el
flujo de authorization code (`/oauth2/authorization/keycloak`) y el
frontend Angular nunca habla con Keycloak directamente. El realm se
provee por importación de un JSON versionado en `e2e/keycloak/` al
arrancar el contenedor, y `e2e/scripts/provision-keycloak.mjs` fija
idempotentemente sobre datos existentes lo que el import no reaplica
(hoy, `loginTheme` y los roles). El login theme `raids-pkmn` solo
sobreescribe `template.ftl` y `login.css` sobre el padre `keycloak`.

El JSON del realm no declara `registrationAllowed`, por lo que vale el
default de Keycloak (`false`). Ver `proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Auto-registro funcional desde la página de login, con el mismo diseño
  que el login.
- Roles del realm renombrados a `ROLE_USER`/`ROLE_ADMIN` con `ROLE_USER`
  como rol por defecto, y el mapeo de autoridades del backend y la
  comprobación `isAdmin` del frontend coherentes con los nombres nuevos.
- Configuración reproducible: primer arranque (import) y datos
  existentes (provisioning idempotente).
- Cobertura e2e del alta y de la autenticación resultante.

**Non-Goals:**

- Verificación de email, SMTP, captcha ni políticas de contraseña nuevas
  (requieren infraestructura que hoy no existe).
- Asignar `ROLE_ADMIN` por defecto: sigue siendo un rol de asignación
  explícita (consola o provisioning), nunca por defecto.
- Reducir los campos del formulario de registro (User Profile): se usa
  el formulario por defecto de Keycloak.
- Un enlace de registro propio en el frontend: el enlace de Keycloak en
  la página de login es suficiente.

## Decisions

### D1. Habilitar el registro solo con configuración del realm

Añadir al JSON del realm `registrationAllowed: true`,
`registrationEmailAsUsername: true` y `verifyEmail: false`. El enlace
*Create account* de la página de login aparece automáticamente y el alta
continúa el mismo flujo OIDC, de modo que `KeycloakSecurityConfig`,
`KeycloakOidcUserService` (principal = `preferred_username`, que con
email-as-username es el email) y el frontend quedan intactos.
Alternativa descartada: un endpoint de registro propio en el backend
(RFC 7591 / Admin API) — duplicaría la lógica de contraseñas y políticas
que Keycloak ya centraliza.

### D2. El diseño de registro se hereda, no se duplica

Keycloak resuelve los temas archivo por archivo: el `register.ftl` se
hereda del padre `keycloak`, pero `template.ftl` y `login.css` se
resuelven primero en el tema hijo `raids-pkmn`. Como el registro usa las
mismas clases `kcForm*` y el CSS ya define `#kc-register-form`, la
página sale con el modelo visual del login sin crear un `register.ftl`.
Solo si la verificación visual (test e2e o inspección manual) detecta
desajustes se añadirá un `register.ftl` propio que importe el mismo
layout. Alternativa descartada: copiar el `register.ftl` del padre al
tema hijo desde el inicio — acoplaría el tema a la versión de Keycloak
(26.8.0) sin beneficio mientras la herencia funcione.

### D3. Fijación idempotente en el provisioning

El `--import-realm` solo aplica en el primer arranque, así que el script
de provisioning fijará la configuración de registro (mismo patrón que
`loginTheme`): leer el realm, comparar y hacer `PATCH` solo si difiere.
Alternativa descartada: depender únicamente del import — dejaría los
stacks locales ya levantados sin registro hasta recrear volúmenes.

### D4. Defaults: email como identificador, sin verificación

`registrationEmailAsUsername: true` simplifica el modelo (un solo
identificador, coincide con el `preferred_username` que ya usa el
backend) y `verifyEmail: false` evita bloquear el alta por falta de
SMTP. El coste —cualquiera puede registrarse con un email ajeno— se
acepta para este despliegue sin datos sensibles; la verificación queda
documentada como paso previo a un despliegue público con SMTP.

### D5. Roles con prefijo `ROLE_` en el propio nombre

Los roles del realm pasan a llamarse `ROLE_USER` y `ROLE_ADMIN` (hoy
`user`/`admin` en minúscula). Como el nombre ya incluye el prefijo,
`KeycloakOidcUserService` deja de anteponer `ROLE_` y usa el nombre tal
cual como autoridad; `GymController` comprueba `ROLE_ADMIN`; `MeController`
conserva su comportamiento de quitar el prefijo, así que `/me` expone
`ADMIN`/`USER` y el frontend (`current-user.service.ts`) pasa a revisar
`'ADMIN'`. Alternativa descartada: mantener los roles en minúscula y
seguir prefijando en el backend — dejaría los nombres inconsistentes con
el resto de convenciones de Spring Security y con el rol por defecto
pedido. El rol por defecto se declara en el JSON del realm
(`defaultRoles`, incluyendo los built-ins `offline_access` y
`uma_authorization`) y el provisioning lo fusiona sin pisar los valores
existentes, reasignando los usuarios de prueba a los nombres nuevos y
eliminando los roles legacy `admin`/`user` una vez reasignados.

## Risks / Trade-offs

- [Herencia de tema inesperada] → El `register.ftl` heredado podría no
  resolver `template.ftl` del hijo en alguna versión de Keycloak →
  Mitigación: verificar visualmente tras habilitar y, si hace falta,
  añadir `register.ftl` propio (D2).
- [Registro abierto] → Cualquiera puede crear cuentas y agotar recursos
  o registrar emails ajenos → Mitigación: política de contraseña del
  realm y, antes de un despliegue público, activar verificación de
  email con SMTP y valorar captcha.
- [Roles legacy en datos existentes] → Stacks con volúmenes antiguos
  seguirían emitiendo roles `admin`/`user` que el backend ya no reconoce
  como `ROLE_ADMIN`/`ROLE_USER` → Mitigación: el provisioning renombra,
  reasigna y elimina los legacy de forma idempotente (D5), y los tests
  de backend/frontend se actualizan en el mismo cambio.
- [Import no reaplicado] → Desarrolladores con volúmenes antiguos no
  verían el cambio solo con el JSON → Mitigación: fijación idempotente
  en el provisioning (D3) y documentación en el test e2e.

## Migration Plan

1. Añadir los campos de registro y los roles renombrados (con rol por
   defecto) al JSON del realm, la fijación idempotente al provisioning
   y el ajuste de mapeo en backend/frontend; añadir el test e2e.
2. Validar en local con volúmenes nuevos y con volúmenes existentes
   (ejecutando el provisioning, que debe renombrar y reasignar sin
   perder a los usuarios de prueba).
3. Rollback: revertir los campos del JSON/provisioning (o fijar
   `registrationAllowed: false` en consola) — las cuentas ya creadas no
   se ven afectadas y el login sigue funcionando.
