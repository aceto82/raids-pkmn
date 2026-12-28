# Tasks

## 1. Servicio y modelos de perfil

- [x] 1.1 Crear `features/user-profile/user-profile.service.ts` con `profileRequest()` (descriptor `HttpResourceRequest` para `GET /api/v1/users/me`) y `updateProfile()` (`PATCH` con reemplazo completo `{ preferredCity, team }`, `null` = sin definir), verificando que el servicio compila y que `pnpm lint` pasa en `frontend/`
- [x] 1.2 Añadir los tipos del perfil (`UserProfile`, `UserProfileUpdateRequest`, `Team`) junto al servicio, verificando que usan los valores en minúscula `red` | `yellow` | `blue` y que no hay casts `as` innecesarios sobre la respuesta de `httpResource`

## 2. Pantalla de perfil `/perfil`

- [x] 2.1 Crear `user-profile.routes.ts` y registrar la ruta lazy `perfil` en `app.routes.ts`, verificando con un test de rutas que `perfil` carga `UserProfileComponent` y que las rutas existentes no cambian
- [x] 2.2 Crear `UserProfileComponent` (standalone, `OnPush`) con formulario reactivo de ciudad y equipo: precarga desde `httpResource` (con el `effect()` documentado solo para escribir el `FormGroup` desde la señal), validación de ciudad (máx. 100 caracteres, no solo espacios) y select de equipo con opción «Sin definir», verificando que el spec cubre precarga con valores, perfil vacío, guardado completo y limpieza de campo a `null`
- [x] 2.3 Implementar en el componente los estados de carga, error al cargar y error al guardar (conservando los valores introducidos y sin navegar), verificando que el spec cubre fallo de carga distinguible del perfil vacío y fallo de guardado

## 3. Reorganización del header

- [x] 3.1 Reescribir `header.component.*`: mover «Raids convocadas» junto a «Inicio», agrupar «Crear gimnasio» y «Mis gimnasios» en un submenú `MatMenu` desde un disparador de icono (solo con sesión) y conservar admin (solo `ADMIN`), tema e indicador de stream, verificando con el spec que ambos ítems navegan a `/nuevo` y `/mios` y que sin sesión no aparece el disparador
- [x] 3.2 Añadir al final del header el avatar circular con la inicial en mayúscula de `CurrentUserService.username` (solo con sesión) que abre un `MatMenu` con «Actualizar perfil» (`/perfil`) y debajo «Cerrar sesión» (mismo `logout()` de POST al backend), eliminando el botón de logout suelto, verificando con el spec que el avatar muestra la inicial, que el menú contiene ambas opciones en ese orden y que sin sesión no aparece el avatar

## 4. Verificación integral

- [x] 4.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 4.2 Ejecutar la suite de tests del frontend (`pnpm test`) y verificar que todo queda en verde, sin regresiones en header, rutas ni features existentes
- [x] 4.3 Verificar manualmente con el backend en marcha: abrir `/perfil` sin perfil guardado, guardar ciudad y equipo, recargar y comprobar la precarga, limpiar un campo y comprobar que queda «sin definir»; y recorrer el header (submenús de gimnasios y avatar, cierre de sesión) con y sin sesión

## Workflow follow-up

- Archivar el change tras cumplir los requisitos de revisión del proyecto (`openspec-verify-change` y luego `openspec-archive-change`).
