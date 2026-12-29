# e2e-testing Specification

## Purpose

Define el contrato de verificación end-to-end del sistema Raids PKMN: un stack de pruebas reproducible sobre la infraestructura de desarrollo, identidades de prueba provisionadas sin secretos en el repositorio, la suite inicial de flujos críticos (incluido el tiempo real entre dos usuarios) y su integración continua.

## Requirements

### Requirement: El stack de pruebas end-to-end es reproducible
El sistema SHALL proporcionar una suite de pruebas end-to-end que se ejecute contra el stack completo (infraestructura de identidad, backend y frontend), levantando automáticamente la infraestructura y los servidores de la aplicación y esperando a que estén listos antes de ejecutar los tests. La suite SHALL poder reutilizar servidores de desarrollo ya en ejecución en lugar de duplicarlos, y el objetivo de las pruebas SHALL ser configurable mediante una variable de entorno.

#### Scenario: Ejecución desde un estado limpio
- **WHEN** se invoca la suite en un entorno que solo tiene Docker disponible
- **THEN** la suite levanta la infraestructura, arranca backend y frontend, espera a que estén listos y ejecuta los tests sin intervención manual

#### Scenario: Reutilización del stack local
- **WHEN** el stack de desarrollo (backend y frontend) ya está en ejecución
- **THEN** la suite reutiliza esos servidores en vez de arrancar servidores duplicados

#### Scenario: Objetivo configurable
- **WHEN** se fija la variable de entorno del objetivo de las pruebas a una URL distinta a la de desarrollo
- **THEN** la suite ejecuta sus pruebas contra ese objetivo sin cambios en el código de los tests

### Requirement: Las identidades de prueba se provisionan sin dejar secretos en el repositorio
El sistema SHALL provisionar en tiempo de ejecución las identidades de prueba (usuarios) y el secreto del cliente que utiliza la suite, a partir de credenciales leídas de variables de entorno (archivo de entorno gitignoreado o variables exportadas). El repositorio SHALL contener únicamente artefactos sin secretos (export del realm y script de provisioning). No SHALL commitarse credenciales, contraseñas ni secretos, incluso de usuarios de prueba. En la ejecución de CI, las credenciales SHALL leerse de GitHub Secrets; ningún workflow versionado SHALL contener credenciales literales de las identidades de prueba.

#### Scenario: Artefactos versionados sin secretos
- **WHEN** se inspeccionan los archivos versionados del repositorio relacionados con las pruebas end-to-end
- **THEN** no contienen credenciales, contraseñas, tokens ni secretos de ningún tipo

#### Scenario: Provisioning en el primer arranque
- **WHEN** la suite se ejecuta contra un Keycloak que aún no tiene el realm ni los usuarios de prueba
- **THEN** el provisioning crea el realm, el cliente y los usuarios de prueba antes de ejecutar los tests

#### Scenario: Faltan credenciales de prueba
- **WHEN** la suite se ejecuta sin las variables de entorno con las credenciales de los usuarios de prueba
- **THEN** la suite falla con un mensaje claro y accionable que indica qué falta, sin exponer ningún secreto

#### Scenario: Credenciales de CI desde GitHub Secrets
- **WHEN** la integración continua ejecuta la suite end-to-end
- **THEN** las credenciales de las identidades de prueba llegan desde GitHub Secrets y el workflow versionado no contiene ningún literal de credenciales

### Requirement: La sesión de prueba se reutiliza entre tests
El sistema SHALL autenticar la suite mediante el flujo de login real por la interfaz de usuario y SHALL almacenar el estado de sesión resultante para reutilizarlo entre tests, sin repetir el flujo OIDC por cada prueba. El estado almacenado SHALL gitignorearse.

#### Scenario: Un solo login por ejecución
- **WHEN** la suite arranca con varios tests configurados
- **THEN** el login se realiza una vez por usuario de prueba y el estado de sesión se reutiliza en el resto de tests

#### Scenario: Estado caducado entre ejecuciones
- **WHEN** el estado de sesión almacenado de una ejecución anterior ha caducado en el servidor
- **THEN** la suite vuelve a autenticarse automáticamente sin intervención manual

### Requirement: La suite inicial cubre los flujos críticos del sistema
La suite inicial SHALL verificar de forma end-to-end los flujos críticos del sistema: acceso sin sesión, flujo de gimnasio con verificación del portapapeles, ciclo de vida de una raid, tiempo real entre dos usuarios y permisos de borrado.

#### Scenario: Acceso sin sesión
- **WHEN** un usuario sin sesión abre la aplicación
- **THEN** la suite verifica que es redirigido al flujo de login

#### Scenario: Flujo de gimnasio y portapapeles
- **WHEN** la suite busca un gimnasio, lo selecciona, rellena el formulario y genera el texto
- **THEN** el texto generado se copia al portapapeles y su contenido coincide con el formato esperado

#### Scenario: Ciclo de vida de la raid
- **WHEN** la suite publica una raid, confirma la asistencia, la quita y la borra como creador
- **THEN** cada operación se refleja en la interfaz y el conteo de confirmados evoluciona como se espera

#### Scenario: Tiempo real entre dos usuarios
- **WHEN** un usuario de prueba publica una raid mientras un segundo usuario de prueba tiene la lista de raids abierta
- **THEN** la raid aparece en la lista del segundo usuario sin recargar la página

#### Scenario: Borrado restringido al creador
- **WHEN** un usuario de prueba que no es el creador intenta borrar una raid ajena
- **THEN** la API responde 403 y la interfaz no muestra el control de borrado para esa raid

### Requirement: La suite es repetible
El sistema SHALL garantizar que la suite pueda ejecutarse sucesivas veces sin limpieza manual entre ejecuciones: las raids creadas por las pruebas SHALL eliminarse al terminar y el estado de las pruebas no SHALL romperse entre ejecuciones consecutivas.

#### Scenario: Ejecuciones consecutivas
- **WHEN** la suite se ejecuta dos veces seguidas sobre el mismo stack
- **THEN** ambas ejecuciones pasan sin limpieza manual intermedia

### Requirement: La integración continua ejecuta la suite end-to-end
El repositorio SHALL incluir un workflow de integración continua que ejecute la suite end-to-end en cada push a la rama principal y en cada pull request, sobre un runner Linux con Docker disponible, usando las versiones de toolchain declaradas por el proyecto e instalando las dependencias desde el lockfile de forma estricta. En caso de fallo, el workflow SHALL subir como artefactos el reporte de tests y las grabaciones de trace disponibles.

#### Scenario: Ejecución verde
- **WHEN** el workflow se ejecuta y todas las pruebas pasan
- **THEN** el workflow termina en verde

#### Scenario: Ejecución roja con artefactos
- **WHEN** una o más pruebas fallan
- **THEN** el workflow termina en rojo y publica el reporte de tests y los traces como artefactos descargables

#### Scenario: Dependencias estrictas
- **WHEN** el workflow instala las dependencias de la suite
- **THEN** usa las versiones exactas del lockfile (`--frozen-lockfile`)

### Requirement: La suite verifica la operabilidad por teclado de los flujos principales
La suite end-to-end SHALL verificar que las acciones principales de la
aplicación son operables usando solo el teclado: seleccionar un gimnasio
desde su botón "Seleccionar", abrir el modal de mapa de una raid desde su
botón "Ver mapa", navegar al inicio desde la marca del header y mostrar el
nombre de un gimnasio desde el marcador del mapa de cercanía. El clic en el
cuerpo de las tarjetas de gimnasio o de raid NO SHALL ejecutar esas acciones.

#### Scenario: Selección de gimnasio por teclado
- **WHEN** la suite enfoca el botón "Seleccionar" de una tarjeta de gimnasio y pulsa Enter
- **THEN** la app navega al formulario con ese gimnasio cargado

#### Scenario: Modal de mapa por teclado
- **WHEN** la suite enfoca el botón "Ver mapa" de una tarjeta de raid y pulsa Enter
- **THEN** se abre el modal de mapa centrado en el gimnasio de la raid

#### Scenario: Navegación al inicio por teclado desde la marca
- **WHEN** la suite enfoca la marca del header y pulsa Enter
- **THEN** la app navega a la pantalla de inicio

#### Scenario: Nombre del gimnasio por teclado en el marcador
- **WHEN** la suite enfoca el marcador de un gimnasio en el mapa de cercanía y pulsa Enter
- **THEN** se muestra el nombre de ese gimnasio

#### Scenario: El clic en el cuerpo de una tarjeta no ejecuta la acción
- **WHEN** la suite hace clic en el cuerpo de una tarjeta de gimnasio o de una tarjeta de raid
- **THEN** no se selecciona el gimnasio ni se abre el modal de mapa

### Requirement: La suite verifica la accesibilidad de las páginas principales con axe
La suite end-to-end SHALL verificar que las páginas principales de la aplicación
no reportan violaciones de accesibilidad de impacto `serious` o `critical`
según axe: la lista de gimnasios, la lista de raids y el formulario de gimnasio.
Las violaciones de impacto `minor` o `moderate` SHALL reportarse pero no SHALL
hacer fallar la prueba.

#### Scenario: Página principal sin violaciones graves
- **WHEN** la suite escanea con axe la lista de gimnasios, la lista de raids y el formulario de gimnasio, ya cargadas y con los datos de prueba presentes
- **THEN** ninguna de las tres páginas reporta violaciones de impacto `serious` o `critical` y el test pasa

#### Scenario: Violación grave detectada
- **WHEN** el escaneo de axe de una página reporta una violación de impacto `serious` o `critical`
- **THEN** el test falla e informa la página, la regla afectada y el elemento responsable

#### Scenario: Violaciones menores no bloquean
- **WHEN** el escaneo de axe de una página reporta únicamente violaciones de impacto `minor` o `moderate`
- **THEN** el test pasa y la salida del test lista esas violaciones como advertencia

### Requirement: La suite verifica el auto-registro
La suite end-to-end SHALL cubrir el auto-registro de un usuario nuevo desde la página de login de Keycloak hasta la sesión autenticada en la aplicación, usando credenciales generadas en tiempo de ejecución.

#### Scenario: Registro exitoso queda autenticado
- **WHEN** un visitante se registra con un email no usado y una contraseña válida desde la página de login
- **THEN** la aplicación muestra la sesión autenticada del usuario recién registrado

#### Scenario: Usuario registrado con rol por defecto
- **WHEN** un visitante completa el registro con un email no usado
- **THEN** el usuario recién registrado posee el rol `ROLE_USER` y no posee el rol `ROLE_ADMIN`

#### Scenario: Registro con email ya registrado es rechazado
- **WHEN** un visitante intenta registrarse con un email que ya tiene una cuenta en el realm
- **THEN** el sistema rechaza el registro y no establece ninguna sesión autenticada