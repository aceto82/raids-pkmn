# Tasks

## 1. Barra de progreso y pie de la tarjeta

- [x] 1.1 Agregar la constante `MAX_CONFIRMED = 20` y el cálculo de progreso (porcentaje clampado al 100%) en `raid-card.component.ts`, verificando con un test que `confirmedCount` por encima del máximo no desborda la barra
- [x] 1.2 Reorganizar el pie en dos filas: hora + acciones de copiar/eliminar arriba; icono `group` + barra `flex: 1` con color del primer tipo + confirmar solo icono abajo, verificando con tests que la hora sigue visible y que el botón de confirmar no muestra texto
- [x] 1.3 Convertir el botón de confirmar a `mat-icon-button` con `MatTooltip` + `aria-label` según el estado y `aria-pressed` conservado, verificando con tests el estado confirmado y que el click sigue emitiendo `toggleConfirm`

## 2. Badges sin texto visible

- [x] 2.1 Reducir los badges a solo icono/símbolo (`✨`, icono de clima, `Osc`) con `MatTooltip` + `aria-label` para los textos completos, verificando con tests que no queda texto visible y que los textos completos quedan en el tooltip

## 3. Copiar el texto formateado

- [x] 3.1 Agregar el botón de copiar (solo icono, `MatTooltip` + `aria-label`) con handler interno que haga `stopPropagation()`, inyectando `Clipboard` y `MatSnackBar`, verificando con tests que el click no abre el modal de mapa
- [x] 3.2 Mapear `Raid → RaidFormData` y reutilizar `FormatService.buildFormat` sin Mapa (y sin línea de nivel si `level` es `null`), verificando con tests el texto copiado y el aviso de confirmación

## 4. Verificación

- [x] 4.1 Ejecutar los tests de `raid-card.component.spec.ts` y verificar que quedan en verde
- [x] 4.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
