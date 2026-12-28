# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Roles de realm admin y user provistos`
- TO: `### Requirement: Roles de realm ROLE_USER y ROLE_ADMIN provistos`

## MODIFIED Requirements

### Requirement: Roles de realm ROLE_USER y ROLE_ADMIN provistos
El realm de la aplicación SHALL definir los roles de realm `ROLE_USER` y
`ROLE_ADMIN` y SHALL crearlos sin pasos manuales en el primer arranque.
`ROLE_USER` SHALL ser el rol por defecto de todo usuario nuevo
(auto-registrado o creado por provisioning). La asignación de
`ROLE_ADMIN` a un usuario SHALL hacerse de forma explícita (consola de
administración o provisioning), nunca por defecto.

#### Scenario: Primer arranque con roles definidos
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** el realm arranca con los roles de realm `ROLE_USER` y
  `ROLE_ADMIN` ya definidos y `ROLE_USER` fijado como rol por defecto

#### Scenario: Usuario nuevo con rol por defecto
- **WHEN** un usuario se registra o se crea en el realm sin asignarle
  ningún rol explícitamente
- **THEN** el usuario SHALL poseer el rol `ROLE_USER` y SHALL no poseer
  el rol `ROLE_ADMIN`

#### Scenario: Usuario nuevo sin rol admin
- **WHEN** se crea un usuario en el realm sin asignarle ningún rol
- **THEN** el usuario SHALL no poseer el rol `ROLE_ADMIN` y el backend lo tratará como usuario común

#### Scenario: Datos existentes con roles renombrados
- **WHEN** se ejecuta el provisioning de Keycloak sobre una base de
  datos que aún define los roles legacy `admin` y `user`
- **THEN** los roles `ROLE_USER` y `ROLE_ADMIN` quedan definidos,
  `ROLE_USER` queda fijado como rol por defecto, los usuarios de
  prueba quedan reasignados a los nombres nuevos y los roles legacy
  quedan eliminados, todo de forma idempotente

#### Scenario: Export de roles sin secretos
- **WHEN** se inspecciona el realm exportado versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario, y la definición de los roles no incluye asignación implícita de `ROLE_ADMIN`

## ADDED Requirements

### Requirement: Auto-registro habilitado en el realm
El realm de la aplicación SHALL permitir el auto-registro de usuarios
desde la página de login, usando el email como identificador de usuario
y sin verificación de email previa al acceso.

#### Scenario: Enlace de registro disponible en el login
- **WHEN** un visitante accede a la página de login del realm de la aplicación
- **THEN** la página ofrece un enlace para crear una cuenta nueva

#### Scenario: Registro con email como identificador
- **WHEN** un visitante completa el formulario de registro con un email y
  una contraseña que cumplen la política del realm
- **THEN** el sistema crea la cuenta usando el email como nombre de usuario
  y continúa el flujo de autenticación hasta establecer la sesión

#### Scenario: Registro sin verificación de email
- **WHEN** un usuario se registra sin haber verificado su email
- **THEN** el sistema SHALL permitirle autenticarse y usar la aplicación
  sin exigir un paso de verificación por correo

### Requirement: La página de registro usa el login theme personalizado
La página de registro del realm de la aplicación SHALL presentarse con el
mismo login theme personalizado `raids-pkmn` que la página de login.

#### Scenario: Registro con el modelo visual de referencia
- **WHEN** un visitante accede a la página de registro del realm de la aplicación
- **THEN** la página muestra la marca de la aplicación sobre el formulario
  centrado, sin tarjeta ni título, sobre fondo oscuro con resplandor
  radial, con inputs oscuros, acentos en `#a87af3` y botón primario
  `#6d28d9` con texto blanco

### Requirement: La configuración de registro se aplica sin pasos manuales
El sistema SHALL habilitar el auto-registro en el realm tanto en el primer
arranque como sobre datos existentes, sin requerir configuración manual en
la consola de administración.

#### Scenario: Primer arranque con el registro habilitado
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos
- **THEN** el realm exportado declara el auto-registro habilitado y la
  página de login ofrece el enlace de registro sin pasos manuales

#### Scenario: Datos existentes con el registro habilitado
- **WHEN** se ejecuta el provisioning de Keycloak sobre una base de datos ya
  existente
- **THEN** la configuración de registro del realm queda fijada de forma
  idempotente y la página de login ofrece el enlace de registro sin pasos
  manuales en consola
