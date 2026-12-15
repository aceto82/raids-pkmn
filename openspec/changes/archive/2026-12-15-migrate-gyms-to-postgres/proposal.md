# Proposal

## Why

Los gimnasios y niveles actuales son datos de ejemplo empaquetados en JSON (`gyms.json`, `niveles.json`) con IDs numéricos y un `raidLevel` por gimnasio. El usuario facilitó `Gimnasios.xlsx` con los datos reales (87 gimnasios de Barrancabermeja y 8 niveles, incluidos MEGA y ELITE) y pidió reemplazar los catálogos con esos datos, cambiar los IDs a UUID, eliminar `raidLevel` de los gimnasios y persistir todo en una base de datos PostgreSQL.

## What Changes

- Añadir PostgreSQL como base de datos de la aplicación: nuevo servicio en `docker-compose.yml` con BD dedicada y dependencias `spring-boot-starter-data-jpa`, driver PostgreSQL y Flyway en el backend.
- Entidades JPA `Gym` (id UUID, name, address, city, lat/lon; **sin** `raidLevel`) y `Nivel` (id UUID, descripcion, icono, estado), reemplazando a los data loaders JSON en memoria.
- Datos iniciales vía migración Flyway generada desde `Gimnasios.xlsx`: 87 gimnasios y 8 niveles con UUIDs fijos y estables.
- API de gimnasios: el parámetro de filtrado `level` deja de existir (sin `raidLevel`); los IDs pasan a UUID en lista y detalle.
- API de niveles: se expone `descripcion` e `icono` (sin campo numérico `nivel`) y el listado devuelve solo los niveles con estado activo (`A`).
- Frontend: modelo `Gym` con `id: string` y sin `raidLevel`; modelo `Nivel` sin campo numérico; el selector de nivel muestra la descripción; se elimina la precarga de nivel desde el gimnasio (decisión D8, invalidated); el texto generado usa la descripción del nivel (`Nivel: MEGA`, `Nivel: ELITE`).
- Actualizar el `Purpose` de las specs `gym-service` y `niveles-service` (mencionan "nivel de raid" y "número de nivel") durante la sincronización del archive.

## Capabilities

### New Capabilities

_(ninguna)_

### Modified Capabilities

- `gym-service`: se reemplaza "Listar gimnasios con filtrado" por "Listar gimnasios con filtrado por ciudad" (elimina el filtro por nivel de raid), se modifica "Obtener detalle de un gimnasio" (IDs UUID) y se reemplaza "Datos de ejemplo precargados" por "Catálogo de gimnasios precargado" (catálogo real de Barrancabermeja persistido en PostgreSQL vía Flyway, sin nivel de raid).
- `niveles-service`: se reemplaza "Listar niveles de incursión" por "Listar niveles de incursión activos" (sin campo numérico, con estado, solo activos) y se modifica "Catálogo de niveles disponible al inicio" (catálogo persistido en PostgreSQL).
- `frontend`: se reemplaza "Rellenar el formulario de la raid" por "Formulario de la raid" (elimina el scenario de nivel precargado desde el gimnasio; el selector muestra la descripción del nivel).

## Impact

- Backend: `pom.xml` (nuevas dependencias), nuevos paquetes de entidades/repositorios, `application.properties` (datasource, Flyway), `docker-compose.yml` (servicio PostgreSQL), eliminación de `gyms.json`, `niveles.json` y sus data loaders/repositorios en memoria.
- Frontend: modelos `gym.ts` y `nivel.ts`, `gym.component.ts` (precarga), `format.service.ts` (línea de nivel), servicios y componentes que usan `id` numérico.
- Infraestructura: nuevo contenedor PostgreSQL (puerto y credenciales vía `.env`, siguiendo el patrón de `db-keycloak`).
- Sin cambios en Keycloak, pokemon-service ni en el flujo de autenticación.