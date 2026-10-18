# Design

## Context

El backend actual es un monolito Spring Boot 4 con Java 21 sin estructura de paquetes definida. No existen APIs REST ni datos almacenados. Los gimnasios son datos de referencia que no cambian frecuentemente.

## Goals / Non-Goals

**Goals:**
- Exponer API REST para consulta de gimnasios.
- Cargar datos desde un recurso JSON embebido en el classpath.
- Soportar filtrado por ciudad y nivel de raid.
- Soportar paginación estándar.

**Non-Goals:**
- CRUD completo con POST/PUT/DELETE (sin administración).
- Persistencia en base de datos.
- Autenticación y autorización.
- Caché.

## Decisions

1. **JSON embebido vs base de datos** — Se usa un archivo JSON en `src/main/resources/gyms.json`. Un `GymDataLoader` lee el archivo al arranque y lo mantiene en memoria. *Alternativa:* H2 embebido. Se descarta para esta fase porque los datos no evolucionan y no se requiere persistencia.

2. **Paquetización `gym` dentro del mismo artefacto** — No se crea un microservicio independiente (no hay service discovery ni comunicación inter-process). Se implementa como paquete `com.raids.pkmn.gym` con controllers, services y models propios. *Alternativa:* módulo Maven separado. Se pospone al necesitar evolución independiente.

3. **DTO immutables con records de Java** — Se usan `record` para las respuestas y solicitudes, siguiendo las convenciones de Java 21.

4. **Filtrado con query parameters** — `?city=&level=&page=&size=` resueltos en el service layer con streams de Java sobre la lista en memoria.

## Risks / Trade-offs

[Risk] Datos estáticos desactualizados → [Mitigation] Se documenta en task.md cómo añadir más gimnasios actualizando el JSON. En el futuro, migrar a DB + admin endpoints.
[Trade-off] Carga total en memoria: viable mientras el catálogo no exceda miles de entradas (~10 MB de JSON).

## Migration Plan

Fase única: añadir un nuevo paquete al proyecto existente. No hay rollback necesario ya que no se modifican APIs ni estructuras existentes.

## Open Questions

Ninguna — los datos de ejemplo de gimnasios pueden ser datos ficticios razonables para Pokémon GO.
