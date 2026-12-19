# Proposal

## Why
La API del backend actual expone todos los endpoints sin autenticación, exponiendo datos sensibles y permitiendo la manipulación no autorizada de la información de las raids. Asegurar la API con Keycloak protegerá los recursos, aplicará roles de usuario y reducirá la superficie de ataque.

## What Changes
- Añadir configuración de Keycloak Spring Security.
- Asegurar todos los endpoints REST existentes bajo `/api/v1/**`.
- Actualizar la configuración de la aplicación para usar el realm y el client de Keycloak desde variables de entorno.
- Añadir tests unitarios e de integración para la autenticación.
- Actualizar Docker Compose para exponer Keycloak y configurar el backend para conectar.
- Documentar los requisitos y la configuración de seguridad.

## Capabilities
### New Capabilities
- **backend-api-security**: Introduce autenticación y acceso basado en roles a todos los endpoints de la API.

### Modified Capabilities
- **gym-service**: Añade el requisito de seguridad de que todos los endpoints de gym-service requieren acceso autenticado vía Keycloak.

## Impact
- Cambios de código en `backend/src/main/java` para añadir la configuración de seguridad y las anotaciones.
- Actualizar `application.yml` (o `application.properties`) para incluir la configuración de Keycloak.
- Modificaciones de Docker Compose para añadir el servicio Keycloak y fijar las variables de entorno.
- Tests bajo `backend/src/test/java` para el acceso autenticado.