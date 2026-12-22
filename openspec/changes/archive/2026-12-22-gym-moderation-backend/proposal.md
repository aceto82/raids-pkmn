# Proposal

## Why

El catálogo de gimnasios es hoy de solo lectura y sembrado por migraciones: no existe forma de que la comunidad proponga un gym nuevo ni de moderar su calidad. Se habilita la creación de gyms por usuarios autenticados con moderación previa: todo gym nuevo nace `PENDIENTE`, solo pasa a `ACTIVO` (el único estado visible) tras revisión de un administrador, y se limita a 20 creaciones por usuario y día para frenar spam.

## What Changes

- **Creación de gyms por usuarios**: nuevo endpoint de escritura `POST /api/v1/gyms` que crea el gym en estado `PENDIENTE`, registra autor y fecha, y rechaza con error cuando el usuario supera 20 creaciones en el día calendario `America/Bogota` (contando todas, sin importar el estado final).
- **Estados de gym**: nuevo campo de estado `PENDIENTE` / `ACTIVO` / `INACTIVO`. Los gyms sembrados por migraciones pasan a `ACTIVO` (backfill), de modo que el catálogo actual no desaparezca.
- **Visibilidad pública restringida a `ACTIVO`**: listado, detalle, ciudades, cercanía y la resolución de gym al crear una raid dejan de devolver gyms `PENDIENTE` o `INACTIVO`. El usuario puede consultar sus propios gyms en cualquier estado; el administrador puede listar y consultar todos, filtrando por estado.
- **Moderación por administradores**: endpoints restringidos a rol `admin` para cambiar el estado de un gym (aprobar `PENDIENTE → ACTIVO`, activar/inactivar) y para editar sus campos (nombre, dirección, ciudad, coordenadas).
- **Roles de Keycloak**: el backend pasa a reconocer roles de realm (`admin`, `user`) desde los claims OIDC de la sesión y expone la identidad/roles del usuario autenticado para el cliente. Los roles se definen en el realm y se asignan a mano; todo usuario sin rol `admin` actúa como `user`.
- **Sin unicidad en creación**: no se impone restricción de duplicados; la detección de duplicados queda en manos de la revisión del administrador.
- El cambio es solo backend: el formulario de creación y el panel de administración del frontend quedan para un cambio posterior que consuma este contrato.

## Capabilities

### New Capabilities

<!-- Ninguna: la moderación de gyms pertenece al capability existente `gym-service` y los roles a `backend-api-security` / `keycloak-docker-compose`. -->

### Modified Capabilities

- `gym-service`: creación de gyms con estado `PENDIENTE`, límite de 20 creaciones por usuario y día (`America/Bogota`), visibilidad pública solo de gyms `ACTIVO`, consulta de los propios gyms y moderación administrativa (cambio de estado y edición de campos).
- `backend-api-security`: reconocimiento de roles de realm de Keycloak en la sesión y autorización por rol (`admin`/`user`); exposición de la identidad y roles del usuario autenticado.
- `keycloak-docker-compose`: definición de los roles de realm `admin` y `user` en el realm exportado y su provisioning.
- `raid-service`: la creación de raids solo admite gyms `ACTIVO`; un gym `PENDIENTE` o `INACTIVO` se rechaza igual que uno inexistente.

## Impact

- **Backend**: feature `gym` — nuevo servicio de escritura y comandos, migración Flyway que añade estado, autor y fecha (y backfill a `ACTIVO`), puerto de persistencia de escritura, y filtrado por estado en lectura y en `GymDirectory`. Configuración de seguridad: converter de roles OIDC y reglas de autorización por rol. Ajuste en `raid` solo en la resolución de gyms.
- **Keycloak / E2E**: realm export con roles de realm; script de provisioning que los cree y los asigne a los usuarios de pruebas según corresponda (sin registrar credenciales en los artifacts).
- **API**: nuevos endpoints de escritura y administración bajo `/api/v1/gyms`; la respuesta de gym incluye su estado. Sin cambios de breaking en los endpoints de lectura para gyms `ACTIVO`.
- **Frontend**: sin cambios en este cambio; se aborda en el cambio siguiente (`gym-moderation-frontend`).
