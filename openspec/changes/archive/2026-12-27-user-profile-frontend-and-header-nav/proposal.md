# Proposal

## Why

El backend ya expone el perfil del usuario autenticado (`GET`/`PATCH /api/v1/users/me`:
ciudad de preferencia y equipo), pero el frontend no tiene ninguna pantalla ni
servicio para consultarlo o actualizarlo, y la navegación principal del header
está desordenada: las acciones de gimnasios son botones sueltos, «Raids
convocadas» está lejos de «Inicio» y el cierre de sesión es un icono sin
contexto de usuario. Este cambio hace el perfil utilizable desde la app y
reordena el header en torno a menús desplegables.

## What Changes

- **Página de perfil `/perfil`** (ruta lazy): muestra y edita la ciudad de
  preferencia y el equipo del usuario autenticado contra
  `GET`/`PATCH /api/v1/users/me`. La edición es de reemplazo completo: se
  envían ambos campos siempre, y un campo vacío se envía como `null`
  («sin definir»). Incluye estados de carga, error y confirmación de guardado,
  y validación espejo de la del backend (ciudad no en blanco y de máximo 100
  caracteres; equipo solo `red`, `yellow` o `blue` o sin definir).
- **Reorganización del header**:
  - «Raids convocadas» pasa a estar junto a «Inicio», como segunda acción de
    la navegación principal.
  - «Crear gimnasio» y «Mis gimnasios» dejan de ser botones sueltos y pasan a
    un submenú desplegable desde un único disparador de icono, visible solo
    con sesión.
  - Al final del header aparece un avatar circular con la inicial en mayúscula
    del nombre de usuario de la sesión, que abre un submenú con «Actualizar
    perfil» (navega a `/perfil`) y, debajo, «Cerrar sesión». El botón de
    logout suelto se elimina; el mecanismo de logout (POST al backend) no
    cambia.
  - La entrada de administración y el toggle de tema conservan su
    comportamiento; solo se reubican dentro del nuevo orden.
- Sin cambios de backend: se consume la API ya implementada en el change
  `add-user-profile` (archivado).

## Capabilities

### New Capabilities

Ninguna. El perfil ya existe como capacidad (`user-profile`, backend); este
cambio solo añade su superficie de frontend y reorganiza la navegación.

### Modified Capabilities

- `user-profile`: se añaden los requisitos de la superficie de frontend del
  perfil: consultar y actualizar el perfil propio desde la pantalla `/perfil`
  (precarga, guardado de reemplazo completo, validación y estados).
- `frontend`: se añaden los requisitos de la reorganización del header:
  submenú de gimnasios, «Raids convocadas» junto a «Inicio» y avatar con
  submenú de perfil y cierre de sesión. Los requisitos existentes de
  navegación (inicio, raids, creación y «Mis gimnasios») se mantienen; solo
  cambia su presentación en el header.

## Impact

- **Frontend**: nueva feature `user-profile` (servicio HTTP y componente de
  la página `/perfil`, con sus tests), nueva ruta lazy en `app.routes.ts`,
  reescritura del header (`header.component.*` y su spec) y primer uso de
  `@angular/material/menu` en la app. Se actualizan los tests de header que
  buscaban los botones de gimnasio y de logout por `aria-label` sueltos.
- **Backend / API**: sin cambios. No se consumen endpoints nuevos.
- **E2E**: si existen flujos que abran el header, deberán abrir los submenús
  antes de pulsar las acciones; no se esperan cambios de rutas ni de datos.
