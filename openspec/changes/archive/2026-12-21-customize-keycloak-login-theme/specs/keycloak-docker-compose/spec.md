# Spec Delta

## ADDED Requirements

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
