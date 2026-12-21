# Design

## Context

Keycloak 26.8.0 se despliega con `docker-compose.yml` en modo `start` y el
realm `raid-pkm-realm` se importa desde `e2e/keycloak/raid-pkm-realm-realm.json`
(`--import-realm`). El login lo renderiza el servidor de Keycloak (redirect del
frontend al backend y a Keycloak), no Angular.

Verificado contra la imagen local `quay.io/keycloak/keycloak:26.8.0` (JAR
`org.keycloak.keycloak-themes-26.8.0.jar`): las plantillas viven en
`theme/base/login/` y el tema `keycloak` declara `parent=base` e
`import=common/keycloak`. El título del realm lo dibuja
`theme/base/login/template.ftl` (líneas 103-106) como
`msg("loginTitleHtml", realm.displayNameHtml)` — `loginTitleHtml={0}` en los
bundles de mensajes — dentro de `#kc-header`, que es parte del layout
compartido por todas las páginas de login. El `displayName` del realm no está
configurado en el export, por lo que el encabezado muestra el nombre del realm.

El provisioning (`e2e/scripts/provision-keycloak.mjs`) ya autentica contra la
Admin REST de Keycloak (token del realm `master`, helper `admin()`) y fija
secret y usuarios de forma idempotente a partir de variables de entorno.

## Goals / Non-Goals

**Goals:**

- Login theme hijo versionado, montado en el contenedor y asignado al realm,
  sin pasos manuales en consola ni en el primer arranque ni sobre datos
  existentes.
- Ocultar el encabezado con el título del realm conservando el comportamiento
  del formulario de login.

**Non-Goals:**

- Branding adicional más allá del modelo visual adoptado (logo propio,
  tipografías, botones sociales o magic link).
- Cambiar el `<title>` de la pestaña del navegador (lo define cada página).
- Página de login propia en Angular ni cambios en backend/frontend.
- Temas de email, cuenta ni administración.

## Decisions

### 1. Tema hijo `raids-pkmn` con `parent=keycloak`

El tema se crea en `keycloak-themes/raids-pkmn/login/theme.properties` con
`parent=keycloak`, heredando así todas las plantillas y recursos del tema
base. Alternativa descartada: `parent=base` con `import=common/keycloak`
(replicar la cadena del tema `keycloak`), innecesaria al heredar del tema
completo.

### 2. Sobrescribir `template.ftl` eliminando solo el bloque `#kc-header`

El tema sobrescribe `template.ftl` con una copia de la de `base/login` a la
que se le retira el bloque `#kc-header` (líneas 103-106). Alternativa
descartada: ocultar el encabezado con `#kc-header { display: none; }` en
`resources/css/login.css`. El CSS es más liviano y no duplica la plantilla,
pero deja el nodo y su envoltorio en el DOM; la eliminación en la plantilla es
explícita, no depende de orden de estilos y cubre todas las páginas de login
de una vez. El resto de la plantilla queda byte a byte idéntico a la original.

### 3. Montaje propio en `/opt/keycloak/themes`

Se añade el volumen `./keycloak-themes:/opt/keycloak/themes:ro` al servicio
`keycloak`, separado del montaje del import. Los temas en el sistema de
archivos no requieren `build`; en modo `start` se cachean, por lo que tras
cambiar el tema hay que reiniciar el contenedor (en `start-dev` no haría
falta).

### 4. `loginTheme` en el export + provisioning para datos existentes

El export declara `"loginTheme": "raids-pkmn"` para el primer arranque. Como
`--import-realm` no reaplica cambios sobre datos existentes, el provisioning
extiende su paso de realm con un `PUT /admin/realms/{realm}` que toma la
representación actual del realm, ajusta solo `loginTheme` y la reenvía, sin
tocar otros campos. Alternativa descartada: fijarlo manualmente en la consola,
porque la capacidad `keycloak-docker-compose` exige arranque sin pasos
manuales. El paso es idempotente: repetirlo deja el mismo estado.

### 5. Modelo visual: sign-in de Raycast (Figma node 3003:3598)

El tema sobrescribe `resources/css/login.css` con una copia del CSS base de
`keycloak` (26.8.0) más overrides al final del archivo que reproducen el
sign-in de Raycast: fondo `radial-gradient(900px 420px at 75% -10%,
rgba(139, 92, 246, 0.22), transparent 70%), #05010d`, sin tarjeta
(`.card-pf` transparente), columna de 360px centrada horizontal y
verticalmente, inputs sobre `#120e19` con borde sutil y radio 8px, textos y
acentos en `#a87af3` y botón primario `#6d28d9` con texto blanco. El `header`
de la plantilla se reemplaza por un bloque de marca con el icono y el nombre
de la aplicación (logo de `frontend/public/favicon.svg` en
`resources/img/logo.svg` y texto "Raids PKMN"), en lugar del título de página.
Alternativa descartada: redefinir variables globales de PatternFly, porque el
tema `keycloak` carga PatternFly v3+v4 y la cobertura de variables difiere;
las reglas directas sobre las clases servidas son deterministas. El modo
desde ahora es oscuro (antes se aplicó la paleta azul de la app); el modo
oscuro de Angular vive en `color-scheme` del documento y no afecta al login.

## Risks / Trade-offs

- [Deriva de la plantilla al subir Keycloak] → `template.ftl` es una copia
  versionada; al actualizar la imagen hay que revisar que el bloque
  `#kc-header` siga en la misma zona y re-aplicar la eliminación.
- [`PUT` del realm sobrescriba campos] → el provisioning debe leer primero la
  representación actual y reenviarla completa, cambiando solo `loginTheme`.
- [Tema cacheado en modo `start`] → tras montar o editar el tema, reiniciar el
  contenedor; documentarlo en la tarea de verificación.
- [Variante gzip cacheada del CSS] → `docker compose restart` conserva la
  capa escribible del contenedor y la variante comprimida puede quedar con el
  CSS anterior (identidad sirve el archivo nuevo, gzip el viejo); tras editar
  el tema usar `docker compose up -d --force-recreate keycloak` para
  invalidar la caché.
- [Efecto sobre todas las páginas de login] → al tocar el layout compartido,
  registro, reset y error también pierden el encabezado; se acepta porque es
  el comportamiento deseado y no altera sus formularios.

## Migration Plan

1. Crear el tema y montar el volumen; declarar `loginTheme` en el export y
   extender el provisioning.
2. Con volúmenes nuevos: `docker compose up -d` y verificar el login sin
   encabezado.
3. Con datos existentes: ejecutar el provisioning y reiniciar el contenedor
   de Keycloak.
4. Rollback: quitar el volumen, restaurar el export sin `loginTheme` y
   ejecutar el provisioning (o fijar `loginTheme` en vacío) — el tema por
   defecto vuelve a mostrar el encabezado.
