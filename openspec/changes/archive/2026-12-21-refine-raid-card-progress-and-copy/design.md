# Design

## Context

La tarjeta de raid (`frontend/src/app/features/raids/raid-card/raid-card.component.ts`) es un componente presentacional standalone con signals y `OnPush`: recibe la `Raid` y reenvía `openMap`, `delete` y `toggleConfirm` al caller (`RaidsComponent`), que hace `stopPropagation()` en sus handlers. El color del primer tipo ya se calcula en `bossTint()` a partir de `POKEMON_TYPE_COLORS`. El texto para redes ya existe en `FormatService.buildFormat(data, gym, level)` (feature `raid-form`), y el patrón de copiar con `Clipboard` (CDK) + `MatSnackBar` ya existe en `gym-card` y en el propio formulario. Ver `proposal.md` para la motivación y la spec delta de `frontend` para el comportamiento requerido.

## Goals / Non-Goals

**Goals:**
- Densificar el pie de la tarjeta: barra de progreso de ancho completo, confirmar solo icono y badges sin texto visible.
- Permitir copiar el texto para redes desde la lista sin salir de la pantalla.

**Non-Goals:**
- Cambios de backend, de la API o del modelo `Raid`.
- Cambiar el formato generado por `FormatService` ni el comportamiento de confirmar/eliminar en el caller.

## Decisions

1. **Máximo de la barra como constante del componente.** `MAX_CONFIRMED = 20` exportada en el archivo de la card, junto al componente que la consume; es un límite de presentación, no de dominio, y no justifica un módulo compartido. Alternativa descartada: definirla en `models/raid.ts`, porque el modelo refleja el shape del backend y no conoce el máximo de visualización.
2. **Barra custom (track + fill) en lugar de `MatProgressBar`.** El relleno toma el color del primer tipo reutilizando `bossTint()` como variable CSS; `MatProgressBar` no existe aún en el proyecto y su theming del relleno en Material 22 exigiría sobreescribir variables internas. La barra custom expone `role="progressbar"` con `aria-valuenow`/`aria-valuemin`/`aria-valuemax` y `aria-valuetext` (`"N de 20 confirmados"`), y el ancho se clampa con `Math.min(100, …)` para no desbordar si `confirmedCount > 20`. Alternativa descartada: mostrar el número junto a la barra, porque el requisito es reemplazar el conteo por la barra.
3. **Layout en dos filas dentro del pie.** Fila 1: hora a la izquierda y acciones de copiar/eliminar (iconos) a la derecha. Fila 2: icono `group`, barra con `flex: 1` y botón de confirmar solo icono. Así la barra ocupa todo el ancho disponible sin perder la hora; una sola fila habría reducido la barra al espacio restante.
4. **Tooltips con `MatTooltip` + `aria-label`.** Consistente con el botón eliminar de la misma tarjeta; se aplica a badges (spans), confirmar y copiar. Alternativa descartada: atributo nativo `title`, usado en `gym-card`, porque retrasa el aviso y no garantiza anuncio por lectores de pantalla.
5. **Copia interna en la card, reutilizando `FormatService`.** La card inyecta `Clipboard`, `MatSnackBar` y `FormatService` (precedente `gym-card`) y mapea `Raid → RaidFormData`: hora `HH:MM` derivada de `raidTime`, `levelId` desde `level?.id`, `confirmed` desde `confirmedCount`, `mapUrl: false`, y sin línea de nivel si `level` es `null`. El handler hace `stopPropagation()` en el template para no abrir el modal de mapa. Alternativa descartada: emitir un output nuevo al caller, porque copiar no necesita estado compartido y el caller ya maneja confirmación/eliminación.

## Risks / Trade-offs

- [La card deja de ser puramente presentacional al inyectar `Clipboard`/`MatSnackBar`] → Mitigación: mismo patrón ya aceptado en `gym-card`; los tests mockean `Clipboard` y `MatSnackBar` igual que en ese componente.
- [La barra custom puede divergir de la accesibilidad de `MatProgressBar`] → Mitigación: `role="progressbar"` con atributos ARIA completos y cobertura de tests sobre el valor expuesto.
- [Si `level` es `null`, el mapeo a `RaidFormData` no tiene `levelId`] → Mitigación: omitir la línea de nivel en el texto copiado, coherente con el chip neutro que ya muestra la tarjeta.

## Migration Plan

Cambio solo de frontend, sin migraciones de datos ni despliegue especial: se despliega con el resto del frontend y se revierte con el commit correspondiente si la revisión visual lo requiere.
