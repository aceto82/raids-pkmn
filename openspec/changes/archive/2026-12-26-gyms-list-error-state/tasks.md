# Tasks

## 1. Admin — rama de error en el panel

- [x] 1.1 Añadir la rama `@else if (gyms.error())` en `admin-gyms.component.html` con `ListStateComponent` (`variant="error"`, `icon="cloud_off"`, mensaje de que no se pudo cargar la lista de gimnasios) entre la rama de carga y la de lista vacía, e importar el componente en `admin-gyms.component.ts` (alias `@shared/...` y entrada en `imports`); verificar que el template no evalúa `gyms.value()` en estado de error
- [x] 1.2 Añadir un test en `admin-gyms.component.spec.ts` que responda la petición con `flush(null, { status: 500 })` y verifique que se muestra el mensaje de error y no el de lista vacía; verificar con el test del componente en verde

## 2. Mis gimnasios — rama de error

- [x] 2.1 Añadir la rama `@else if (gyms.error())` en `my-gyms.component.html` con `ListStateComponent` (`variant="error"`, `icon="cloud_off"`, mensaje de que no se pudo cargar la lista de tus gimnasios) entre la rama de carga y la de lista vacía, e importar el componente en `my-gyms.component.ts` (alias `@shared/...` y entrada en `imports`); verificar que el template no evalúa `gyms.value()` en estado de error
- [x] 2.2 Añadir un test en `my-gyms.component.spec.ts` que responda la petición con `flush(null, { status: 500 })` y verifique que se muestra el mensaje de error y no el estado vacío; verificar con el test del componente en verde

## 3. Verificación

- [x] 3.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde
- [x] 3.2 Ejecutar los tests de `admin-gyms` y `my-gyms` y verificar que pasan, incluidos los casos de error

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
