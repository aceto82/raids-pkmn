# Tasks

## 1. Preparación y configuración

- [x] 1.1 Añadir la dependencia de Keycloak Spring Security a `backend/pom.xml` y verificar que Maven la resuelve.
- [x] 1.2 Añadir las propiedades de configuración de Keycloak a `backend/src/main/resources/application.yml` (realm, client-id, client-secret, auth-server-url) obtenidas de variables de entorno.
- [x] 1.3 Crear la clase `KeycloakSecurityConfig` que extiende `KeycloakWebSecurityConfigurerAdapter` y habilitar la seguridad de método global.
- [x] 1.4 Actualizar `docker-compose.yml` para incluir el servicio Keycloak (usando la imagen oficial) y fijar las variables de entorno para realm y client.

## 2. Asegurar endpoints

- [x] 2.1 Anotar los endpoints de `GymController` con `@PreAuthorize("isAuthenticated()")` para exigir autenticación.
- [x] 2.2 Añadir tests unitarios en `backend/src/test/java/.../GymControllerTest.java` para verificar 401 en peticiones no autenticadas.
- [x] 2.3 Añadir tests de integración con un token de Keycloak mockeado para verificar 200 en peticiones autenticadas.

## 3. Documentación

- [x] 3.1 Actualizar el README o la documentación interna para explicar cómo ejecutar el backend con Keycloak.
- [x] 3.2 Añadir instrucciones de Docker para configurar Keycloak en el entorno de desarrollo.

## 4. Verificación

- [x] 4.1 Ejecutar `mvn test` para asegurar que todos los tests pasan.
- [x] 4.2 Desplegar la aplicación localmente con `docker-compose up` y confirmar que acceder a `/api/v1/gyms` sin un token devuelve 401.
- [x] 4.3 Confirmar que proporcionar un token de Keycloak válido devuelve los datos esperados.