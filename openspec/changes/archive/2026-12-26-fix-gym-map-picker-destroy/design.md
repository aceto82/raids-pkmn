# Design

## Context

`GymMapPickerComponent` crea su mapa de Leaflet en `initMap()`, invocado desde
`afterNextRender` y con carga diferida de Leaflet (`await import('leaflet')`).
El componente guarda la instancia en `private map` y registra listeners
(`click` en el mapa, `dragend` en el marcador), pero no implementa `OnDestroy`.
`NearbyGymsMapComponent` ya resuelve el mismo problema con `implements
OnDestroy` y `ngOnDestroy()` que llama a `map?.remove()` y anula sus
referencias. El `effect()` del picker no requiere limpieza manual: Angular lo
descarta al destruir el componente. Ver `proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Liberar la instancia de Leaflet y sus listeners al destruir el componente,
  reutilizando el patrón de `NearbyGymsMapComponent`.
- Evitar inicializar el mapa si la destrucción ocurre durante el `await` de la
  carga diferida de Leaflet.

**Non-Goals:**

- Cambiar el comportamiento visible del picker (clic, arrastre, sincronización
  con los campos numéricos).
- Refactorizar `NearbyGymsMapComponent` (tiene el mismo hueco de carrera, pero
  queda fuera del alcance de este cambio; se deja anotado para un cambio
  posterior).
- Extraer un componente/base común para los dos mapas.

## Decisions

### 1. `OnDestroy` con `map?.remove()` y anulación de referencias

Implementar `ngOnDestroy()` en el picker que llame a `map?.remove()` y ponga a
`null` `map` y `marker`, espejo de `NearbyGymsMapComponent`. `map.remove()`
elimina el mapa, sus layers (incluido el marcador) y sus listeners; no hace
falta llamar `marker.remove()` por separado. Alternativa descartada: usar
`DestroyRef`/`takeUntilDestroyed` — innecesario, porque no hay suscripciones
manuales: los únicos recursos son la instancia de Leaflet y sus listeners.

### 2. Guard de destrucción tras el `await` de `import('leaflet')`

Añadir una bandera `destroyed` (o equivalente) fijada en `ngOnDestroy()` y
comprobada tras el `await import('leaflet')` en `initMap()`: si el componente
ya se destruyó, `initMap()` retorna sin crear el mapa ni marcar `ready`.
Alternativa descartada: limitarse al patrón de `NearbyGymsMapComponent` sin
guard — deja abierta la carrera destrucción-durante-la-carga, que es justo el
escenario que el delta de spec exige cubrir.

### 3. Test con Leaflet real

Añadir `gym-map-picker.component.spec.ts` siguiendo el enfoque de
`nearby-gyms-map.component.spec.ts` (Leaflet real bajo Karma/ChromeHeadless,
sin mocks del módulo): crear el fixture, esperar a que el mapa se inicialice y
destruirlo con `fixture.destroy()`, verificando que no se produce error y que
el contenedor queda sin mapa activo. El escenario de destrucción durante la
carga se cubre destruyendo el fixture antes de que resuelva la importación
diferida.

## Risks / Trade-offs

- [Destruir el fixture antes de que Leaflet cargue puede ser frágil según el
  timing del navegador] → Mitigación: el test acepta el estado final (sin
  mapa inicializado ni error) en lugar de un timing exacto; si la carrera no
  es reproducible de forma fiable, el escenario queda cubierto solo por el
  guard y se documenta en la tarea.
- [El guard introduce una bandera de estado nueva] → Mitigación: es un booleano
  de solo escritura en `ngOnDestroy`, sin efectos sobre el flujo normal.
