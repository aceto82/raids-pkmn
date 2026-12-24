# Tasks

## 1. Bean Clock compartido

- [x] 1.1 Crear `shared/config/ClockConfig` con un único `@Bean Clock` devolviendo `Clock.systemDefaultZone()` y verificar que el contexto levanta sin ambigüedad de beans (`mvn -Dtest='*Context*Test' test` o arranque de la aplicación)
- [x] 1.2 Verificar que no existe ningún otro `@Bean Clock` ni constructor delegante de reloj en el proyecto (`grep -rn "Clock" backend/src/main/java` muestra solo el bean y los servicios que lo consumen)

## 2. Inyección en RaidReadService

- [x] 2.1 Añadir campo `private final Clock clock` y parámetro `Clock` al único constructor de `RaidReadService`, y reemplazar los 2 `OffsetDateTime.now()` (`listActive` con ciudad y `listActiveNearby`) por `OffsetDateTime.now(clock)`; verificar con `grep -n "OffsetDateTime.now()"` que no quedan usos sin `clock` en el archivo
- [x] 2.2 Actualizar `RaidReadServiceTest`: `@Mock Clock` con stubbing de `instant()` y `getZone()` a un instante fijo, fixtures basadas en una constante `FIXED_NOW` derivada de ese instante (sin `OffsetDateTime.now()`), y verificar que `mvn -Dtest=RaidReadServiceTest test` pasa

## 3. Inyección en RaidWriteService

- [x] 3.1 Añadir campo `private final Clock clock` y parámetro `Clock` al único constructor de `RaidWriteService`, y reemplazar los 4 `OffsetDateTime.now()` (`create`, `confirm`, `cleanupExpired`, guarda de actividad) por `OffsetDateTime.now(clock)`; verificar con `grep -n "OffsetDateTime.now()"` que no quedan usos sin `clock` en el archivo
- [x] 3.2 Actualizar `RaidWriteServiceTest`: `@Mock Clock` con stubbing de `instant()` y `getZone()` a un instante fijo, fixtures basadas en una constante `FIXED_NOW` derivada de ese instante (sin `OffsetDateTime.now()`), y verificar que `mvn -Dtest=RaidWriteServiceTest test` pasa, incluidos los casos de borde de ventana (publicación a 3 h, actividad a 20 min, retención a 24 h)

## 4. Verificación integral

- [x] 4.1 Ejecutar la suite completa del backend (`mvn test`) y verificar que pasa sin regresiones, incluida la inyección de `Clock` en los tests de integración que construyen el contexto real
- [x] 4.2 Confirmar que `GymWriteService` quedó intacto (fuera de alcance) y que el cambio no toca controllers, puertos, dominio, migraciones ni frontend

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
