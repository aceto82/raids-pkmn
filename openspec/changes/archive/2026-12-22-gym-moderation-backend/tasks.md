# Tasks

## 1. Dominio y migración

- [x] 1.1 Crear la migración `V6` que añade `status`, `created_by` y `created_at` a `gym` y hace backfill de los gyms existentes a `ACTIVO`, y verificar con un test de integración que el catálogo precargado sigue visible tras migrar
- [x] 1.2 Añadir `GymStatus` (`PENDIENTE`, `ACTIVO`, `INACTIVO`) y los campos `createdBy`/`createdAt` al agregado `Gym`, con métodos de transición de estado y de edición de campos, y verificar con tests de dominio que las transiciones y la edición se comportan como se define

## 2. Visibilidad pública restringida a ACTIVO

- [x] 2.1 Filtrar por estado `ACTIVO` en listado, detalle, ciudades y cercanía de `GymReadService`/`GymRepositoryAdapter` (detalle no activo → 404), y verificar con tests de servicio y de adapter que gyms `PENDIENTE`/`INACTIVO` no aparecen en ninguna vía
- [x] 2.2 Añadir vías de lectura separadas para "mis gyms" (por `createdBy`) y para el administrador (por estado y por id sin restricción), y verificar con tests que un usuario solo ve sus propios gyms y el administrador ve todos
- [x] 2.3 Verificar que `GymDirectory` (vía `GymDirectoryAdapter`) solo resuelve gyms `ACTIVO`, con un test que confirma que crear una raid sobre un gym `PENDIENTE` o `INACTIVO` se rechaza igual que sobre uno inexistente

## 3. Escritura y moderación

- [x] 3.1 Implementar `GymWriteService` con comandos propios (`CreateGymCommand`, `UpdateGymCommand`, `ChangeGymStatusCommand`), creación en `PENDIENTE` con autor y fecha, y ampliar el puerto de salida con `save`, consultas de administración y conteo por autor/rango de fecha, verificando con tests de servicio la creación y la edición
- [x] 3.2 Aplicar la cuota de 20 creaciones por usuario y día calendario `America/Bogota` (contando todas las creaciones del día) respondiendo 429 al excederla, y verificar con tests que el cupo se reinicia al día siguiente y es independiente por usuario
- [x] 3.3 Exponer `POST /api/v1/gyms`, `GET /api/v1/gyms/mine`, `PUT /api/v1/gyms/{id}/status` y `PUT /api/v1/gyms/{id}` (con validación en el borde web y mapeo a comandos), y verificar con tests de controller que los códigos de respuesta y la validación coinciden con los specs

## 4. Roles de Keycloak y `/me`

- [x] 4.1 Añadir el converter OIDC que mapea `realm_access.roles` a autoridades `ROLE_*` y registrarlo en `oauth2Login`, y verificar con tests de seguridad que una sesión con rol `admin` accede a endpoints de administrador y una sin él recibe 403
- [x] 4.2 Proteger los endpoints de moderación con `@PreAuthorize("hasRole('ADMIN')")` y verificar con tests de controller que un usuario común recibe 403 sin modificar el gym
- [x] 4.3 Exponer `GET /api/v1/me` con la identidad y roles de la sesión autenticada (401 sin autenticación), y verificar con un test de controller que devuelve el usuario y sus roles

## 5. Realm y provisioning de Keycloak

- [x] 5.1 Definir los roles de realm `admin` y `user` en el realm export versionado sin secretos ni asignación implícita de `admin`, y verificar que el archivo sigue siendo válido JSON sin credenciales
- [x] 5.2 Extender `e2e/scripts/provision-keycloak.mjs` para crear los roles de forma idempotente y asignar `admin` solo al usuario de pruebas dedicado (por variables de entorno), y verificar que el script no asigna `admin` a los usuarios comunes de pruebas

## 6. Verificación de integración

- [x] 6.1 Ejecutar la suite de backend (`./mvnw verify` en `backend/`) y verificar que todos los tests pasan, incluidos los nuevos de dominio, servicio, adapter, controller y seguridad
- [x] 6.2 Validar el cambio con `openspec validate gym-moderation-backend` y verificar que no reporta errores

## Workflow follow-up

- Implementar el cambio frontend (`gym-moderation-frontend`) tras cerrar este contrato de API.
- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
