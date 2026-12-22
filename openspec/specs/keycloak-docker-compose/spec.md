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

### Requirement: Roles de realm admin y user provistos
El realm de la aplicación SHALL definir los roles de realm `admin` y `user` y SHALL crearlos sin pasos manuales en el primer arranque. La asignación de `admin` a un usuario SHALL hacerse de forma explícita (consola de administración o provisioning), nunca por defecto.

#### Scenario: Primer arranque con roles definidos
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** el realm arranca con los roles de realm `admin` y `user` ya definidos

#### Scenario: Usuario nuevo sin rol admin
- **WHEN** se crea un usuario en el realm sin asignarle ningún rol
- **THEN** el usuario SHALL no poseer el rol `admin` y el backend lo tratará como usuario común

#### Scenario: Export de roles sin secretos
- **WHEN** se inspecciona el realm exportado versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario, y la definición de los roles no incluye asignación implícita de `admin`
