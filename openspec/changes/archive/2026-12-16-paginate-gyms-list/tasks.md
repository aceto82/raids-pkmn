# Tasks

## 1. Búsqueda de texto en el backend

- [x] 1.1 Añadir el parámetro `search` (contains case-insensitive sobre nombre y dirección, combinable con `city`) al endpoint `GET /api/v1/gyms` en `GymController`, `GymService` y la consulta del repositorio, con sus pruebas unitarias, y verificar con `mvn test` que cubren búsqueda sola, ciudad sola, combinación y paginación

## 2. Paginación y búsqueda en servidor en el frontend

- [x] 2.1 Ampliar `gyms.service.ts` para aceptar `page`, `size`, `search` y `city`, y actualizar `gyms.component.ts` para cargar páginas en servidor con tamaño 8, enviar la búsqueda con debounce (~300ms) y resetear a la página 0 al buscar, retirando el filtrado en cliente; verificar en el navegador que escribir en el buscador dispara la petición correcta y reinicia la página

## 3. Paginador según el diseño de Figma

- [x] 3.1 Implementar el paginador (ventana de hasta 5 números, página activa como cuadrado relleno, raya separadora, total de páginas, chevron prev/next deshabilitados en los extremos, oculto con una sola página) en ambos temas, verificando visualmente contra el nodo 3003:735 del diseño de referencia

## 4. Verificación de integración

- [x] 4.1 Ejecutar `ng test` y `ng build`, y validar el flujo completo (cargar página 1, navegar, buscar, sin coincidencias) contra el backend real; pedir al usuario las credenciales de Keycloak para la prueba autenticada, sin asumir credenciales

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.