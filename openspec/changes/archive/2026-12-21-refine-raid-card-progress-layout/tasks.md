# Tasks

## 1. Color del icono del gimnasio

- [x] 1.1 Agregar el mapeo `GYM_COLORS` (amarillo, azul, rojo y neutro para blanco) en `raid-form/models/raid-form.ts`, verificando con un test que cubra los cuatro valores
- [x] 1.2 Aplicar el color del equipo al icono del gimnasio de la tarjeta con un `computed`, verificando con tests que el icono toma el color según `gymColor`

## 2. Orden del pie y conteo visible

- [x] 2.1 Intercambiar las filas del pie para que la de progreso (icono `group` + barra + confirmar) quede arriba y la de hora + copiar/eliminar debajo, verificando con tests que el orden se mantiene y que confirmar sigue a la derecha de la barra
- [x] 2.2 Mostrar el conteo visible debajo de la barra en formato `N de 20`, verificando con tests que se muestra el conteo y que `aria-valuetext` conserva el texto completo

## 3. Verificación

- [x] 3.1 Ejecutar los tests de `raid-card.component.spec.ts` y verificar que quedan en verde
- [x] 3.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
