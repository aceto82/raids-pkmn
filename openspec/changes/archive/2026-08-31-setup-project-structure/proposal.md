## Why

El repositorio es un proyecto nuevo y vacío, sin código de aplicación ni estructura de build. Antes de empezar cualquier trabajo de funcionalidad, el proyecto necesita una estructura de monorepo clara que separe el backend (Java 21 + Spring Boot 4) del frontend (Angular 22), además de un simple script de shell para desplegar cada parte de forma independiente o ambas a la vez.

## What Changes

- Crear una estructura de directorios de monorepo que separe `backend/` (Spring Boot) y `frontend/` (Angular).
- Añadir scaffolding mínimo para cada parte de modo que se reconozcan como unidades desplegables independientes.
- Añadir un script de shell `deploy.sh` (en la raíz del repo) que acepta argumentos para desplegar el backend, el frontend o ambos.
- Añadir el manifiesto de la aplicación (`agents.md`) para documentar el stack para los agentes.
- **Sin código de funcionalidad de la aplicación**: este change solo establece la estructura y las herramientas de despliegue.

## Capabilities

### New Capabilities
- `project-structure`: Estructura de monorepo que separa backend y frontend como directorios distintos, cada uno con su propia configuración de build y ciclo de vida.
- `deployment`: Un script `deploy.sh` capaz de desplegar el backend, el frontend o ambos a la vez mediante un simple contrato de CLI.

### Modified Capabilities
<!-- No se modifica ninguna capacidad existente; el repo actualmente no tiene specs. -->

## Impact

- **Directorios**: Nuevos directorios `backend/` y `frontend/` añadidos en la raíz del repo.
- **Herramientas**: Nuevo `deploy.sh` en la raíz del repo.
- **Dependencias**: Introduce la configuración de toolchain Java 21 / Spring Boot 4 y la configuración de Angular 22; aún no hay dependencias compartidas.
- **Sistemas**: Flujo de trabajo de desarrollo/despliegue local.