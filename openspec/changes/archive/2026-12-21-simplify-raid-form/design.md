# Design

## Context

El cambio se limita a un único componente standalone: `RaidFormComponent` (`frontend/src/app/features/raid-form/`) y su spec. No hay cambios de backend ni de API: `RaidsService.createRaid` y `RaidCreateRequest` ya transportan todos los datos que el formulario envía hoy. La generación/copia del texto ya existe en la vista de raids (`raid-card` con `FormatService`), por lo que no se toca ni `FormatService` ni `RaidFormData`: el campo `mapUrl` queda sin uso desde el formulario, pero sigue siendo parte del contrato del servicio compartido.

El formulario hoy no usa `(ngSubmit)`: los botones actúan por `(click)`, y `generate()` es el único sitio que marca todos los campos como tocados cuando el formulario es inválido; `publish()` sale en silencio en ese caso.

## Goals / Non-Goals

**Goals:**

- Un único CTA primario ("Crear raid") que envía el formulario por `ngSubmit`, con los errores visibles al enviar un formulario inválido.
- Placeholder de la card del jefe con la misma estructura de dos zonas que la card con jefe elegido.
- Eliminar el código muerto de la vía de generación del formulario y el checkbox "URL mapa".

**Non-Goals:**

- No se cambia el formato del texto, `FormatService`, `RaidFormData` ni la tarjeta de raid de la vista de raids.
- No se toca el iframe de mapa del gimnasio ni el modal de mapa de la vista de raids.
- No se renombra el endpoint ni el payload de creación de la raid.

## Decisions

1. **Envío por `(ngSubmit)` en vez de `(click)`**: el `<form>` escucha `(ngSubmit)` y el botón queda como `type="submit"` sin manejador de clic. El manejador valida primero: si el formulario es inválido, `markAllAsTouched()` y retorno (recupera el comportamiento que hoy solo tenía `generate()`); si es válido, ejecuta la creación actual. Alternativa descartada: mantener `(click)` en el botón, que dejaba la validación de errores al envío en silencio y no respondía a Enter en los inputs.
2. **Renombrar la vía de publicación a creación**: `publish()` pasa a `createRaid()`, la señal `publishing` a `creating`, la clase `publish-button` a `create-button` y la etiqueta visible a "Crear raid". El método conserva la lógica actual (construcción de `RaidCreateRequest`, `finalize` para resetear el estado de envío, navegación a `/raids` y aviso de error). Alternativa descartada: conservar `publish()`/`publishing` por dentro y solo cambiar la etiqueta, que dejaría el código hablando de "publicar" una acción que ahora es "crear".
3. **Placeholder espejo sin estado extra**: el `@else` de la card reutiliza las clases de estructura `.boss-info`/`.boss-panel` con contenido vacío: `N°---` y el mensaje actual a la izquierda, y el icono `pest_control` centrado en el panel con el fondo neutro ya previsto por `panelColor()` cuando no hay tipo (`var(--rp-surface-strong)`). No se añaden señales ni computeds nuevos: `firstTypeColor()` ya devuelve el gris de fallback sin jefe. Alternativa descartada: barras skeleton de nombre/tipos, que implican un nuevo estado visual sin información real que representar.
4. **Borrado acotado de la vía de generación**: se eliminan `generate()`, `generatedText`, el bloque `.generated` y sus estilos, y las inyecciones de `FormatService` y `Clipboard` del componente. `RaidFormData` y `FormatService` se dejan intactos porque los consume `raid-card`. Alternativa descartada: eliminar también `mapUrl` del modelo y del servicio, que obligaría a tocar la vista de raids y su spec por un campo que ya viaja como `false` fijo.

## Risks / Trade-offs

- [El botón queda `disabled` mientras el formulario sea inválido, así que `markAllAsTouched()` solo se ve al pulsar Enter en un input válido en forma] → Mitigation: el `disabled` se mantiene por consistencia con el resto de campos, y el `ngSubmit` cubre el envío por teclado; la visibilidad de errores al pulsar el botón deshabilitado no se garantiza, igual que hoy.
- [Renombrar `publish()`/`publishing`/`publish-button` rompe tests y selectores que referencien los nombres viejos] → Mitigation: el cambio de tests se hace en la misma tarea que el componente, sin dejar referencias cruzadas.
- [Quitar `mapUrl` del formulario no elimina la línea de Mapa del texto en ningún sitio, porque la tarjeta ya la genera con `mapUrl: false`] → Mitigation: sin riesgo de regresión; la spec delta lo fija explícitamente.
