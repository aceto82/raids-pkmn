# Tasks

## 1. Login theme personalizado

- [x] 1.1 Crear `keycloak-themes/raids-pkmn/login/theme.properties` con `parent=keycloak` y verificar que el archivo declara la herencia del tema base
- [x] 1.2 Crear `keycloak-themes/raids-pkmn/login/template.ftl` como copia de `theme/base/login/template.ftl` de Keycloak 26.8.0 sin el bloque `#kc-header` (líneas 103-106) y verificar que el resto de la plantilla coincide con la original
- [x] 1.3 Crear `keycloak-themes/raids-pkmn/login/resources/css/login.css` como copia del CSS base de Keycloak 26.8.0 con overrides de la paleta de la aplicación (primario índigo `#004cf1`/`#3d6bff`, terciario teal `#008580`/`#00a19b`) y verificar que el CSS servido incluye los overrides
- [x] 1.4 Reemplazar los overrides de paleta por el modelo visual de Raycast (Figma node 3003:3598): fondo `#05010d`, sin tarjeta ni título, inputs `#120e19` con borde blanco al 5% y botón primario blanco, y verificar que el CSS servido incluye el modelo
- [x] 1.5 Añadir el bloque de marca (icono de `frontend/public/favicon.svg` en `resources/img/logo.svg` y nombre "Raids PKMN") en el `header` de `template.ftl`, sustituyendo el título de página, y verificar que el logo y el nombre se renderizan
- [x] 1.6 Ajustar el estado visual final: centrado vertical del formulario, textos y acentos en `#a87af3`, botón `#6d28d9` con texto blanco, borde inferior acentuado en el botón de mostrar contraseña al hacer hover y fondo radial `radial-gradient(900px 420px at 75% -10%, rgba(139, 92, 246, 0.22), transparent 70%), #05010d`, y verificar con captura que todo se aplica

## 2. Despliegue y realm

- [x] 2.1 Montar `./keycloak-themes:/opt/keycloak/themes:ro` en el servicio `keycloak` de `docker-compose.yml` y verificar que el servicio levanta sin errores
- [x] 2.2 Declarar `"loginTheme": "raids-pkmn"` en `e2e/keycloak/raid-pkm-realm-realm.json` y verificar que el JSON sigue siendo válido y sin secretos

## 3. Provisioning sobre datos existentes

- [x] 3.1 Extender `e2e/scripts/provision-keycloak.mjs` para fijar `loginTheme` del realm vía la Admin REST (leer la representación actual, ajustar solo `loginTheme` y reenviarla) y verificar que la operación es idempotente ejecutándola dos veces
- [x] 3.2 Documentar en el script que el paso de `loginTheme` cubre bases de datos ya existentes, donde `--import-realm` no reaplica cambios, y verificar que el comentario refleja el flujo real

## 4. Verificación de integración

- [x] 4.1 Levantar el stack con volúmenes nuevos y verificar que la página de login no muestra el título del realm y el inicio de sesión funciona sin pasos manuales en consola
- [x] 4.2 Con datos existentes, ejecutar el provisioning y reiniciar el contenedor de Keycloak, y verificar que la página de login usa el tema personalizado sin encabezado
- [x] 4.3 Reiniciar el contenedor de Keycloak y verificar que el CSS servido del tema incluye los overrides de la paleta y la página de login sigue sin encabezado y funcional
- [x] 4.4 Reiniciar el contenedor de Keycloak y verificar que el CSS servido incluye el modelo visual de Raycast y la página de login sigue sin encabezado y funcional
- [x] 4.5 Recrear el contenedor de Keycloak y verificar con captura que la marca (icono y nombre) se muestra sobre el formulario sin romper el layout
- [x] 4.6 Recrear el contenedor de Keycloak (no solo reiniciarlo, para invalidar la caché de la variante gzip del CSS) y verificar con captura el estado visual final

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
