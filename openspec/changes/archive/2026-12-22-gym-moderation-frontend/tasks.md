# Tasks

## 1. Base: modelo, servicio y usuario actual

- [x] 1.1 Extender el modelo `Gym` con `status`, `createdBy` y `createdAt` y ampliar `GymsService` con peticiones de lectura de `/mine` y `/admin`, y escrituras `create`, `changeStatus` y `update`, verificando con tests de servicio que las URLs, parámetros y cuerpos coinciden con la API
- [x] 1.2 Implementar `CurrentUserService` sobre `GET /api/v1/me` con signals de `username`, `roles` e `isAdmin`, y verificar con un test que deriva `isAdmin` solo cuando el rol `admin` está presente

## 2. Rutas y guard de rol

- [x] 2.1 Añadir las subrutas lazy `nuevo`, `mios` y `admin` en `gyms.routes.ts` y un guard que protege `admin` según el rol del usuario actual, verificando con tests de rutas que un usuario sin rol `admin` no accede al panel y uno con rol sí
- [x] 2.2 Mostrar en el header la entrada al panel de administración solo para usuarios con rol `admin`, y verificar con un test del componente que la entrada aparece y desaparece según el rol

## 3. Formulario de gym con mapa

- [x] 3.1 Crear `GymFormComponent` (crear y editar) con campos nombre, dirección, ciudad y coordenadas validadas, mapa OSM embebido y botón de geolocalización, verificando con tests que un envío incompleto o con coordenada fuera de rango no dispara la petición
- [x] 3.2 Conectar el formulario a `GymsService.create`/`update` con confirmación y manejo de errores (incluido el 429) vía snackbar, y verificar con tests que un envío válido crea el gym y que un 429 muestra el mensaje del backend conservando los valores
- [x] 3.3 Reemplazar el iframe de vista previa por un mapa interactivo de Leaflet con tiles de OSM (clic para colocar el marcador, arrastre para afinar) sincronizado bidireccionalmente con los campos numéricos, verificando con tests que un clic y un arrastre actualizan la coordenada del formulario y que editar los campos reubica el marcador
- [x] 3.4 Añadir geocodificación inversa (Nominatim) al fijar la coordenada en el mapa: rellenar dirección y ciudad automáticamente con debounce, solo si el usuario no los ha editado, y conservar los valores si no hay respuesta, verificando con tests que el relleno ocurre y que una edición manual no se sobrescribe

## 4. Pantallas de usuario y administración

- [x] 4.1 Crear la pantalla `mios` que lista los gimnasios propios con badge de estado y estado vacío, y verificar con un test que muestra cada gym con su estado
- [x] 4.2 Crear la pantalla `admin` con filtro por estado, acciones aprobar/inactivar/reactivar y edición reutilizando el formulario prellenado, y verificar con tests que cambiar el estado actualiza la lista y que editar conserva el estado

## 5. Verificación

- [x] 5.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde
- [x] 5.2 Ejecutar la suite de tests del frontend (`pnpm test`) y verificar que todos pasan
- [x] 5.3 Añadir cobertura E2E (Playwright) del flujo crear gym como usuario común y aprobarlo como administrador, y verificar que el test pasa con los usuarios de pruebas de Keycloak (credenciales por variables de entorno)
- [x] 5.4 Validar el cambio con `openspec validate gym-moderation-frontend` y verificar que no reporta errores

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
