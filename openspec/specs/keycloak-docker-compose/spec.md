# keycloak-docker-compose Specification

## Purpose
Define la configuración de Docker Compose para desplegar Keycloak con un backend PostgreSQL, facilitando un despliegue local o de CI rápido.

## Requirements

### Requirement: Keycloak docker-compose proporciona los servicios Keycloak y PostgreSQL

El sistema SHALL proporcionar un archivo docker-compose.yml que define los servicios Keycloak y PostgreSQL, con variables de entorno para las credenciales de la base de datos y volúmenes para la persistencia.

#### Scenario: Despliegue correcto de Keycloak con PostgreSQL

- **WHEN** un usuario ejecuta `docker compose up -d` en el directorio que contiene el archivo
- **THEN** el servicio Keycloak arranca y es accesible, y el servicio PostgreSQL está levantado y listo para servir como base de datos para Keycloak

### Requirement: Keycloak arranca con el realm de la aplicación provisto
El servicio Keycloak de docker-compose SHALL arrancar con el realm de la aplicación provisto mediante el import de un realm-export versionado sin secretos; el export SHALL definir el realm y el cliente del backend, incluidas sus redirect URIs y post-logout URIs. El secreto del cliente y las credenciales de los usuarios de prueba SHALL fijarse o crearse en tiempo de ejecución desde variables de entorno, de modo que la autenticación funcione sin configuración manual en la consola.

#### Scenario: Primer arranque sin configuración manual
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** Keycloak arranca con el realm y el cliente de la aplicación ya creados y el flujo de login funciona sin pasos manuales en la consola

#### Scenario: Export sin secretos
- **WHEN** se inspecciona el realm-export versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario

#### Scenario: Reinicios sin perder datos
- **WHEN** Keycloak se reinicia sobre datos existentes
- **THEN** el import no destruye ni duplica el realm ni sus datos existentes

### Requirement: Login theme personalizado versionado y montado
El sistema SHALL versionar un login theme hijo de `keycloak` en el repositorio
y montarlo en el contenedor de Keycloak en modo solo lectura, de modo que el
tema sea parte del despliegue reproducible de docker-compose.

#### Scenario: Tema disponible en el despliegue
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos
- **THEN** el contenedor de Keycloak sirve el login theme personalizado
  `raids-pkmn` desde el directorio montado

#### Scenario: Tema sin secretos
- **WHEN** se inspecciona el directorio de temas versionado
- **THEN** no contiene credenciales, tokens ni secretos

### Requirement: La página de login no muestra el título del realm
El login theme personalizado SHALL ocultar el encabezado que muestra el título
del realm (`#kc-header`), conservando el resto del formulario de autenticación
de Keycloak sin cambios de comportamiento.

#### Scenario: Inicio de sesión sin título del realm
- **WHEN** un usuario accede a la página de login del realm de la aplicación
- **THEN** la página no muestra el título del realm y el formulario de
  usuario/contraseña funciona como en el tema por defecto

### Requirement: El login theme sigue el modelo visual de referencia
El login theme personalizado SHALL presentar la página de login con el modelo
visual oscuro de referencia (sign-in de Raycast): fondo oscuro con resplandor
radial, sin tarjeta, formulario centrado, inputs oscuros con borde sutil,
textos y acentos en `#a87af3`, botón primario `#6d28d9` con texto blanco y
bloque de marca con el icono y el nombre de la aplicación.

#### Scenario: Login con el modelo visual de referencia
- **WHEN** un usuario accede a la página de login del realm de la aplicación
- **THEN** la página muestra la marca (icono y nombre) sobre el formulario
  centrado, sin tarjeta ni título, sobre fondo oscuro con resplandor radial,
  con inputs oscuros, acentos en `#a87af3` y botón primario `#6d28d9` con
  texto blanco

### Requirement: El login theme se aplica sin pasos manuales
El sistema SHALL asignar el login theme personalizado al realm tanto en el
primer arranque como sobre datos existentes, sin requerir configuración manual
en la consola de administración.

#### Scenario: Primer arranque con el tema asignado
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos
- **THEN** el realm exportado declara el login theme personalizado y la página
  de login lo usa sin pasos manuales

#### Scenario: Datos existentes con el tema aplicado
- **WHEN** se ejecuta el provisioning de Keycloak sobre una base de datos ya
  existente
- **THEN** el login theme del realm queda fijado de forma idempotente y la
  página de login lo usa sin pasos manuales en consola

### Requirement: Roles de realm ROLE_USER y ROLE_ADMIN provistos
El realm de la aplicación SHALL definir los roles de realm `ROLE_USER` y `ROLE_ADMIN` y SHALL crearlos sin pasos manuales en el primer arranque. `ROLE_USER` SHALL ser el rol por defecto de todo usuario nuevo (auto-registrado o creado por provisioning). La asignación de `ROLE_ADMIN` a un usuario SHALL hacerse de forma explícita (consola de administración o provisioning), nunca por defecto.

#### Scenario: Primer arranque con roles definidos
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** el realm arranca con los roles de realm `ROLE_USER` y `ROLE_ADMIN` ya definidos y `ROLE_USER` fijado como rol por defecto

#### Scenario: Usuario nuevo con rol por defecto
- **WHEN** un usuario se registra o se crea en el realm sin asignarle ningún rol explícitamente
- **THEN** el usuario SHALL poseer el rol `ROLE_USER` y SHALL no poseer el rol `ROLE_ADMIN`

#### Scenario: Usuario nuevo sin rol admin
- **WHEN** se crea un usuario en el realm sin asignarle ningún rol
- **THEN** el usuario SHALL no poseer el rol `ROLE_ADMIN` y el backend lo tratará como usuario común

#### Scenario: Datos existentes con roles renombrados
- **WHEN** se ejecuta el provisioning de Keycloak sobre una base de datos que aún define los roles legacy `admin` y `user`
- **THEN** los roles `ROLE_USER` y `ROLE_ADMIN` quedan definidos, `ROLE_USER` queda fijado como rol por defecto, los usuarios de prueba quedan reasignados a los nombres nuevos y los roles legacy quedan eliminados, todo de forma idempotente

#### Scenario: Export de roles sin secretos
- **WHEN** se inspecciona el realm exportado versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario, y la definición de los roles no incluye asignación implícita de `ROLE_ADMIN`

### Requirement: Auto-registro habilitado en el realm
El realm de la aplicación SHALL permitir el auto-registro de usuarios desde la página de login, usando el email como identificador de usuario y sin verificación de email previa al acceso.

#### Scenario: Enlace de registro disponible en el login
- **WHEN** un visitante accede a la página de login del realm de la aplicación
- **THEN** la página ofrece un enlace para crear una cuenta nueva

#### Scenario: Registro con email como identificador
- **WHEN** un visitante completa el formulario de registro con un email y una contraseña que cumplen la política del realm
- **THEN** el sistema crea la cuenta usando el email como nombre de usuario y continúa el flujo de autenticación hasta establecer la sesión

#### Scenario: Registro sin verificación de email
- **WHEN** un usuario se registra sin haber verificado su email
- **THEN** el sistema SHALL permitirle autenticarse y usar la aplicación sin exigir un paso de verificación por correo

### Requirement: La página de registro usa el login theme personalizado
La página de registro del realm de la aplicación SHALL presentarse con el mismo login theme personalizado `raids-pkmn` que la página de login.

#### Scenario: Registro con el modelo visual de referencia
- **WHEN** un visitante accede a la página de registro del realm de la aplicación
- **THEN** la página muestra la marca de la aplicación sobre el formulario centrado, sin tarjeta ni título, sobre fondo oscuro con resplandor radial, con inputs oscuros, acentos en `#a87af3` y botón primario `#6d28d9` con texto blanco

### Requirement: La configuración de registro se aplica sin pasos manuales
El sistema SHALL habilitar el auto-registro en el realm tanto en el primer arranque como sobre datos existentes, sin requerir configuración manual en la consola de administración.

#### Scenario: Primer arranque con el registro habilitado
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos
- **THEN** el realm exportado declara el auto-registro habilitado y la página de login ofrece el enlace de registro sin pasos manuales

#### Scenario: Datos existentes con el registro habilitado
- **WHEN** se ejecuta el provisioning de Keycloak sobre una base de datos ya existente
- **THEN** la configuración de registro del realm queda fijada de forma idempotente y la página de login ofrece el enlace de registro sin pasos manuales en consola

### Requirement: Keycloak se reinicia automáticamente tras una detención no intencional
El servicio `keycloak` del `docker-compose.yml` base SHALL declarar
`restart: unless-stopped`, igual que los servicios PostgreSQL del stack, para
que Docker lo vuelva a levantar tras una detención no intencional sin
intervención manual, y lo mantenga detenido cuando la parada es intencional.

#### Scenario: Reinicio automático tras un fallo
- **WHEN** el contenedor de Keycloak se detiene por un fallo o reinicio del host
- **THEN** Docker lo reinicia automáticamente y Keycloak vuelve a quedar accesible sin intervención manual

#### Scenario: Parada intencional respetada
- **WHEN** el usuario detiene Keycloak intencionalmente (por ejemplo, `docker compose stop keycloak` o `docker compose down`)
- **THEN** el contenedor permanece detenido y no se reinicia automáticamente

#### Scenario: Política declarada en el stack base
- **WHEN** se inspecciona la configuración resuelta del stack base (`docker compose config`)
- **THEN** el servicio `keycloak` declara `restart: unless-stopped`
