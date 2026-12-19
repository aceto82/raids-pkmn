# Design

## Context
El backend usa Spring Boot 4 y un único microservicio (`gym-service`) que expone endpoints REST para datos de gyms. Actualmente, estos endpoints son públicos sin autenticación. Keycloak ya está configurado en el proyecto vía variables de entorno, pero el backend carece de la integración de Spring Security para exigir autenticación.

## Goals / Non-Goals
**Goals:**
- Integrar Keycloak Spring Security en el backend.
- Asegurar todos los endpoints `/api/v1/**`.
- Preservar la lógica de negocio y el flujo de datos existentes.
- Proporcionar tests y documentación claros.

**Non-Goals:**
- Introducir un nuevo proveedor de autenticación.
- Refactorizar el modelo de dominio o la capa de persistencia.

## Decisions
1. **Usar el adaptador Keycloak Spring Security** – el proyecto ya tiene la configuración de Keycloak en `.env`; el adaptador proporciona validación de JWT y mapeo de roles.
2. **Seguridad de método global** – anotar los controladores o usar `@PreAuthorize` para exigir roles, manteniendo la seguridad declarativa.
3. **Configuración vía `application.yml`** – las variables de entorno se mapearán a las propiedades de Keycloak.
4. **Mantener el `docker-compose.yml` existente** – añadir el servicio Keycloak y exponer los puertos requeridos, pero no cambiar los servicios existentes.

## Risks / Trade-offs
- **Riesgo:** Una mala configuración de Keycloak puede exponer endpoints; mitigado por tests unitarios y de integración.
- **Riesgo:** Impacto en el rendimiento de las comprobaciones de seguridad; despreciable para el tráfico actual.
- **Trade-off:** Requiere que los desarrolladores entiendan los claims de JWT; mitigado por una documentación clara.