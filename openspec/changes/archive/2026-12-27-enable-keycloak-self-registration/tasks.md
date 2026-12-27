# Tasks

## 1. Realm exportado

- [x] 1.1 Añadir al JSON del realm (`e2e/keycloak/raid-pkm-realm-realm.json`)
  `registrationAllowed: true`, `registrationEmailAsUsername: true` y
  `verifyEmail: false`; renombrar los roles `admin`/`user` a
  `ROLE_ADMIN`/`ROLE_USER` y declarar `defaultRoles` con `ROLE_USER`
  (incluyendo los built-ins `offline_access` y `uma_authorization`), y
  verificar que el archivo sigue siendo JSON válido sin secretos
  (`python3 -m json.tool`).
- [x] 1.2 Arrancar el stack con volúmenes nuevos y verificar que la
  página de login muestra el enlace de registro, que un registro con
  email y contraseña válidos crea la cuenta y establece la sesión, y
  que el usuario nuevo posee `ROLE_USER` y no `ROLE_ADMIN`.

## 2. Provisioning idempotente

- [x] 2.1 Extender `e2e/scripts/provision-keycloak.mjs` para fijar la
  configuración de registro del realm (mismo patrón que `loginTheme`:
  leer, comparar y `PATCH` solo si difiere), garantizar los roles
  `ROLE_USER`/`ROLE_ADMIN`, fusionar `ROLE_USER` en `defaultRoles` sin
  pisar los valores existentes, reasignar los usuarios de prueba a los
  nombres nuevos y eliminar los roles legacy `admin`/`user` una vez
  reasignados; verificar que dos ejecuciones consecutivas dejan el
  realm en el mismo estado sin errores.
- [x] 2.2 Verificar sobre una base de datos ya existente (sin recrear
  volúmenes) que ejecutar el provisioning habilita el registro, renombra
  los roles y que la página de login ofrece el enlace de registro.

## 3. Backend: mapeo de autoridades con los nombres nuevos

- [x] 3.1 Cambiar `KeycloakOidcUserService` para usar el nombre del rol
  tal cual como autoridad (sin anteponer `ROLE_`) y verificar que
  `KeycloakOidcUserServiceTest` pasa con roles `ROLE_ADMIN`/`ROLE_USER`.
- [x] 3.2 Cambiar las comprobaciones `hasAuthority('ROLE_admin')` de
  `GymController` a `ROLE_ADMIN` y verificar que los tests de backend
  afectados pasan.
- [x] 3.3 Actualizar los fixtures de tests que usan autoridades
  `ROLE_admin`/`ROLE_user` (p. ej. `GlobalExceptionHandlerTest`) y
  verificar que la suite de backend pasa completa.

## 4. Frontend: `isAdmin` con el nombre nuevo

- [x] 4.1 Cambiar `current-user.service.ts` para revisar `'ADMIN'` en
  lugar de `'admin'` y actualizar `current-user.service.spec.ts`;
  verificar que los tests del frontend pasan.
- [x] 4.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar
  que ambos quedan en verde.

## 5. Diseño de la página de registro

- [x] 5.1 Verificar visualmente la página de registro con el tema
  `raids-pkmn`: marca sobre el formulario centrado, sin tarjeta ni
  título, fondo oscuro con resplandor radial, acentos en `#a87af3` y
  botón primario `#6d28d9`. Si hay desajustes, añadir
  `keycloak-themes/raids-pkmn/login/register.ftl` importando el mismo
  layout y volver a verificar.
- [x] 5.2 Alinear el bloque de registro del login con el tema oscuro.
  El enlace «Register» se renderizaba con el estilo genérico de
  PatternFly light (tiro a franja gris `#kc-info-wrapper` con
  `#F0F0F0` e indentación negativa, y enlace azul `#0099d3` al hover).
  Se añadieron reglas al final de
  `keycloak-themes/raids-pkmn/login/resources/css/login.css` que
  transparentan la franja, neutralizan el margen negativo y presentsan
  la acción como botón secundario contorneado (fondo transparente,
  borde `#6d28d9`, radio 8px, texto `#a87af3`, relleno `#6d28d9` en
  hover/focus), sin competir con el botón primario «Sign In».
  Verificado en el navegador: `#kc-info-wrapper` transparente, enlace
  `flex`, borde `1px #6d28d9`, radio 8px, alto 44px.
  **Nota**: Keycloak cachea los recursos del tema; `docker compose
  restart` no basta para que el navegador reciba el CSS nuevo — hace
  falta `docker compose up -d --force-recreate keycloak` (el CSS se
  sirve con `Cache-Control: max-age=2592000`).

## 6. Cobertura e2e

- [x] 6.1 Añadir un test e2e que registre un usuario nuevo con
  credenciales generadas en tiempo de ejecución (sin secretos
  versionados) desde la página de login y verifique la sesión
  autenticada en la aplicación y que el usuario posee `ROLE_USER` y no
  `ROLE_ADMIN`; verificar que el test pasa en la suite.
- [x] 6.2 Añadir un test e2e que intente registrarse con un email ya
  existente y verifique que el registro es rechazado y no se establece
  sesión; verificar que el test pasa en la suite.

## 7. Verificación de integración

- [x] 7.1 Ejecutar la suite e2e completa y verificar que pasa, incluido
  el flujo de login existente (sin regresiones).
- [x] 7.2 Verificar que no queda ninguna referencia a los roles legacy
  `admin`/`user` en backend, frontend ni provisioning (salvo la lógica
  de limpieza legacy de 2.1) y que el diff del cambio se limita a los
  archivos previstos en la propuesta.

> Nota 7.1: suite e2e completa en verde (25 tests), incluido `auth.spec.ts`
> (login existente) y los nuevos `registration.spec.ts`.
>
> Nota 7.2: no queda ninguna referencia a los roles legacy fuera de la lógica
> de limpieza. El diff incluye, además de los archivos previstos, la
> corrección de `gym.created_at` descrita en la sección siguiente.

## Corrección adicional: `gym.created_at` NOT NULL

Bug pre-existente destapado por la suite e2e: el catálogo sembrado (V2/V5) se
insertó sin `created_at` (la columna se añadió después en V6 como nullable), y
PostgreSQL coloca los NULL primero en un orden `DESC`. El panel de administración
(`ORDER BY created_at DESC`) situaba todo el catálogo sembrado delante de los
gimnasios recién creados, que no llegaban nunca a la primera página.

- [x] Migración `V7__gym_created_at_not_null.sql`: backallea las filas
  sembradas con la fecha del sistema, fija `DEFAULT now()` y marca la columna
  `NOT NULL`.
- [x] El agregado `Gym` pasa a exigir `createdAt` no nulo; el constructor de
  gimnasios precargados usa la fecha del sistema.
- [x] Tests de dominio, aplicación y migración actualizados; `./mvnw test`
  en verde (370 tests) y suite e2e en verde (25 tests).

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
