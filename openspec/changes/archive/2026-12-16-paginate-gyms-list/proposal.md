# Proposal

## Why

La página inicial carga 100 gimnasios en una sola petición y filtra nombre/dirección en el cliente. Con una paginación real (8 registros por página) el filtrado en cliente rompería el comportamiento ya especificado (la búsqueda debe encontrar coincidencias en todo el catálogo), y el diseño de referencia (Raycast, nodo 3003:735 del archivo "Raycast.com → Web Pages UI") define un paginador que hoy no existe. El backend ya expone `page`/`size` y filtrado por ciudad, pero carece de búsqueda de texto.

## What Changes

- **Backend**: añadir parámetro de búsqueda de texto (`search`, contains case-insensitive sobre nombre y dirección) al endpoint `GET /api/v1/gyms`, coexistiendo con el parámetro `city` existente (ambos combinables). La paginación (`page`, `size`) no cambia.
- **Frontend**: la lista se carga paginada en servidor con **8 registros por página**; la búsqueda se envía al servidor (con debounce para no disparar una petición por tecla) y **resetea a la página 0**; se elimina el filtrado en cliente.
- **Paginador** según el diseño de Figma: ventana de hasta 5 números de página, página activa como cuadrado relleno, Raya separadora, total de páginas y chevron prev/next (deshabilitados en los extremos). Se oculta cuando hay una sola página.
- No hay cambios de rutas, dependencias ni credenciales.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `gym-service`: el requirement de listado pasa a incluir búsqueda de texto además del filtrado por ciudad (se renombra el requirement para reflejarlo).
- `frontend`: el requirement de listar/buscar cambia a búsqueda y paginación en servidor; se añade un requirement de paginación con su paginador al estilo del diseño.

## Impact

- Backend: `GymController` (nuevo parámetro), `GymService` (firma de búsqueda) y consulta del repositorio (nombre/dirección contains case-insensitive); sus pruebas unitarias.
- Frontend: `gyms.service.ts` (parámetros de página/tamaño/búsqueda/ciudad), `gyms.component.ts` (estado de paginación, debounce, reset de página, retiro del filtrado en cliente) y nuevos estilos/componente del paginador en ambos temas.
- Sin cambios en base de datos ni en la API pública de autenticación.